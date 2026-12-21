package app.inkmaster.domain.content

import app.inkmaster.domain.json.Json
import app.inkmaster.domain.json.JsonShapeException
import app.inkmaster.domain.json.JsonValue
import app.inkmaster.domain.json.arrField
import app.inkmaster.domain.json.asArr
import app.inkmaster.domain.json.asBool
import app.inkmaster.domain.json.asFloat
import app.inkmaster.domain.json.asInt
import app.inkmaster.domain.json.asStr
import app.inkmaster.domain.json.intField
import app.inkmaster.domain.json.jsonArray
import app.inkmaster.domain.json.jsonObject
import app.inkmaster.domain.json.objField
import app.inkmaster.domain.json.optArrField
import app.inkmaster.domain.json.optBoolField
import app.inkmaster.domain.json.optIntField
import app.inkmaster.domain.json.optStrField
import app.inkmaster.domain.json.optStrListField
import app.inkmaster.domain.json.strField
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.StoryParagraph
import app.inkmaster.domain.language.Word
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point

const val CONTENT_SCHEMA_VERSION: Int = 1

class UnsupportedContentVersionException(val found: Int) :
    IllegalArgumentException("Unsupported content schema version $found (expected $CONTENT_SCHEMA_VERSION)")

class ContentValidationException(message: String) : IllegalArgumentException(message)

/**
 * Parses and validates a shipped content asset. Stroke points are stored in the
 * unit writing box (0..1) so the app never needs to know source coordinate sizes.
 */
object ContentJson {

    fun decode(text: String): ContentBundle {
        val root = Json.parse(text)
        val schema = root.objField("schemaVersion").asInt("$.schemaVersion")
        if (schema != CONTENT_SCHEMA_VERSION) throw UnsupportedContentVersionException(schema)

        val languageCode = root.strField("language")
        val language = LanguageId.entries.firstOrNull { it.code == languageCode }
            ?: throw ContentValidationException("Unknown language '$languageCode'")

        val levels = root.arrField("levels").items.mapIndexed { i, v ->
            parseLevel(v, language, "$.levels[$i]")
        }
        requireUnique(levels.map { it.id }, "level id")

        val characters = root.arrField("characters").items.mapIndexed { i, v ->
            parseCharacter(v, language, "$.characters[$i]")
        }
        requireUnique(characters.map { it.id }, "character id")

        val words = root.optArrField("words").mapIndexed { i, v ->
            parseWord(v, language, "$.words[$i]")
        }
        requireUnique(words.map { it.id }, "word id")

        val sentences = root.optArrField("sentences").mapIndexed { i, v ->
            parseSentence(v, language, "$.sentences[$i]")
        }
        requireUnique(sentences.map { it.id }, "sentence id")

        val stories = root.optArrField("stories").mapIndexed { i, v ->
            parseStory(v, language, "$.stories[$i]")
        }
        requireUnique(stories.map { it.id }, "story id")

        val bundle = ContentBundle(
            language = language,
            levels = levels,
            characters = characters,
            words = words,
            sentences = sentences,
            stories = stories
        )
        validateReferences(bundle)
        return bundle
    }

    /** Serializes a bundle back to content JSON. Used by the pipeline, tests and export tooling. */
    fun encode(bundle: ContentBundle): String {
        val root = jsonObject(
            "schemaVersion" to JsonValue.Num(CONTENT_SCHEMA_VERSION.toDouble()),
            "language" to JsonValue.Str(bundle.language.code),
            "levels" to jsonArray(bundle.levels.map { level ->
                jsonObject(
                    "id" to JsonValue.Str(level.id),
                    "name" to JsonValue.Str(level.name),
                    "order" to JsonValue.Num(level.order.toDouble()),
                    "isAdvanced" to JsonValue.Bool(level.isAdvanced)
                )
            }),
            "characters" to jsonArray(bundle.characters.map { ch ->
                jsonObject(
                    "id" to JsonValue.Str(ch.id),
                    "levelId" to JsonValue.Str(ch.levelId),
                    "glyph" to JsonValue.Str(ch.glyph),
                    "reading" to JsonValue.Str(ch.reading),
                    "meaning" to JsonValue.Str(ch.meaning),
                    "tags" to jsonArray(ch.tags.map { JsonValue.Str(it) }),
                    "strokes" to jsonArray(ch.strokes.map { stroke ->
                        jsonObject(
                            "index" to JsonValue.Num(stroke.index.toDouble()),
                            "points" to jsonArray(stroke.points.map { p ->
                                jsonArray(listOf(JsonValue.Num(p.x.toDouble()), JsonValue.Num(p.y.toDouble())))
                            })
                        )
                    })
                )
            }),
            "words" to jsonArray(bundle.words.map { w ->
                jsonObject(
                    "id" to JsonValue.Str(w.id),
                    "levelId" to JsonValue.Str(w.levelId),
                    "text" to JsonValue.Str(w.text),
                    "reading" to JsonValue.Str(w.reading),
                    "meaning" to JsonValue.Str(w.meaning),
                    "characterIds" to jsonArray(w.characterIds.map { JsonValue.Str(it) })
                )
            }),
            "sentences" to jsonArray(bundle.sentences.map { s ->
                jsonObject(
                    "id" to JsonValue.Str(s.id),
                    "levelId" to JsonValue.Str(s.levelId),
                    "text" to JsonValue.Str(s.text),
                    "reading" to JsonValue.Str(s.reading),
                    "translation" to JsonValue.Str(s.translation),
                    "characterIds" to jsonArray(s.characterIds.map { JsonValue.Str(it) })
                )
            }),
            "stories" to jsonArray(bundle.stories.map { st ->
                jsonObject(
                    "id" to JsonValue.Str(st.id),
                    "levelId" to JsonValue.Str(st.levelId),
                    "title" to JsonValue.Str(st.title),
                    "titleReading" to JsonValue.Str(st.titleReading),
                    "paragraphs" to jsonArray(st.paragraphs.map { p ->
                        jsonObject(
                            "text" to JsonValue.Str(p.text),
                            "reading" to JsonValue.Str(p.reading),
                            "translation" to JsonValue.Str(p.translation)
                        )
                    }),
                    "characterIds" to jsonArray(st.characterIds.map { JsonValue.Str(it) }),
                    "reviewedBy" to (st.reviewedBy?.let { JsonValue.Str(it) } ?: JsonValue.Null),
                    "reviewedOn" to (st.reviewedOn?.let { JsonValue.Str(it) } ?: JsonValue.Null)
                )
            })
        )
        return Json.stringify(root, pretty = true)
    }

    private fun parseLevel(v: JsonValue, language: LanguageId, path: String): Level {
        val id = v.strField("id", path)
        if (id.isBlank()) throw ContentValidationException("$path.id must not be blank")
        val name = v.strField("name", path)
        val order = v.intField("order", path)
        val isAdvanced = v.optBoolField("isAdvanced", path, false)
        return Level(id = id, language = language, name = name, order = order, isAdvanced = isAdvanced)
    }

    private fun parseCharacter(v: JsonValue, language: LanguageId, path: String): Character {
        val id = v.strField("id", path)
        if (id.isBlank()) throw ContentValidationException("$path.id must not be blank")
        val levelId = v.strField("levelId", path)
        val glyph = v.strField("glyph", path)
        if (glyph.isBlank()) throw ContentValidationException("$path.glyph must not be blank")
        val reading = v.strField("reading", path)
        val meaning = v.strField("meaning", path)
        val tags = v.optStrListField("tags", path)
        val strokesRaw = v.arrField("strokes", path).items
        if (strokesRaw.isEmpty()) {
            throw ContentValidationException("$path ('$id') has zero strokes")
        }
        val strokes = strokesRaw.mapIndexed { i, s ->
            val sp = "$path.strokes[$i]"
            val index = s.objField("index", sp).asInt("$sp.index")
            if (index != i) {
                throw ContentValidationException("$sp.index must be $i (got $index) for character '$id'")
            }
            val pointsRaw = s.arrField("points", sp).items
            if (pointsRaw.isEmpty()) {
                throw ContentValidationException("$sp.points must not be empty for character '$id'")
            }
            val points = pointsRaw.mapIndexed { pi, p ->
                val arr = p.asArr("$sp.points[$pi]")
                if (arr.items.size != 2) {
                    throw ContentValidationException("$sp.points[$pi] must be [x, y]")
                }
                val x = arr.items[0].asFloat("$sp.points[$pi][0]")
                val y = arr.items[1].asFloat("$sp.points[$pi][1]")
                if (!x.isFinite() || !y.isFinite()) {
                    throw ContentValidationException("$sp.points[$pi] has a non-finite coordinate")
                }
                if (x < -0.0001f || x > 1.0001f || y < -0.0001f || y > 1.0001f) {
                    throw ContentValidationException("$sp.points[$pi] is outside the unit box: ($x, $y)")
                }
                Point(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
            }
            // Collapse consecutive duplicate points to keep resampling well conditioned.
            val deduped = ArrayList<Point>(points.size)
            for (p in points) {
                if (deduped.isEmpty() || deduped.last() != p) deduped.add(p)
            }
            ExpectedStroke(index = index, points = deduped)
        }
        return Character(
            id = id,
            language = language,
            levelId = levelId,
            glyph = glyph,
            reading = reading,
            meaning = meaning,
            strokes = strokes,
            tags = tags
        )
    }

    private fun parseWord(v: JsonValue, language: LanguageId, path: String): Word = Word(
        id = v.strField("id", path),
        language = language,
        levelId = v.strField("levelId", path),
        text = v.strField("text", path),
        reading = v.strField("reading", path),
        meaning = v.strField("meaning", path),
        characterIds = v.optStrListField("characterIds", path)
    )

    private fun parseSentence(v: JsonValue, language: LanguageId, path: String): Sentence = Sentence(
        id = v.strField("id", path),
        language = language,
        levelId = v.strField("levelId", path),
        text = v.strField("text", path),
        reading = v.strField("reading", path),
        translation = v.strField("translation", path),
        characterIds = v.optStrListField("characterIds", path)
    )

    private fun parseStory(v: JsonValue, language: LanguageId, path: String): Story {
        val paragraphsRaw = v.arrField("paragraphs", path).items
        if (paragraphsRaw.isEmpty()) {
            throw ContentValidationException("$path.paragraphs must not be empty")
        }
        val paragraphs = paragraphsRaw.mapIndexed { i, p ->
            val pp = "$path.paragraphs[$i]"
            StoryParagraph(
                text = p.strField("text", pp),
                reading = p.strField("reading", pp),
                translation = p.optStrField("translation", pp) ?: ""
            )
        }
        return Story(
            id = v.strField("id", path),
            language = language,
            levelId = v.strField("levelId", path),
            title = v.strField("title", path),
            titleReading = v.optStrField("titleReading", path) ?: "",
            paragraphs = paragraphs,
            characterIds = v.optStrListField("characterIds", path),
            reviewedBy = v.optStrField("reviewedBy", path),
            reviewedOn = v.optStrField("reviewedOn", path)
        )
    }

    private fun validateReferences(bundle: ContentBundle) {
        val levelIds = bundle.levels.map { it.id }.toSet()
        val characterIds = bundle.characters.map { it.id }.toSet()

        fun checkLevel(kind: String, id: String, levelId: String) {
            if (levelId !in levelIds) {
                throw ContentValidationException("$kind '$id' references unknown level '$levelId'")
            }
        }

        fun checkCharacters(kind: String, id: String, refs: List<String>) {
            for (ref in refs) {
                if (ref !in characterIds) {
                    throw ContentValidationException("$kind '$id' references unknown character '$ref'")
                }
            }
        }

        bundle.characters.forEach {
            checkLevel("character", it.id, it.levelId)
            checkCharacters("character", it.id, emptyList())
        }
        bundle.words.forEach {
            checkLevel("word", it.id, it.levelId)
            checkCharacters("word", it.id, it.characterIds)
        }
        bundle.sentences.forEach {
            checkLevel("sentence", it.id, it.levelId)
            checkCharacters("sentence", it.id, it.characterIds)
        }
        bundle.stories.forEach {
            checkLevel("story", it.id, it.levelId)
            checkCharacters("story", it.id, it.characterIds)
        }
    }

    private fun requireUnique(ids: List<String>, what: String) {
        val seen = HashSet<String>()
        for (id in ids) {
            if (!seen.add(id)) throw ContentValidationException("Duplicate $what '$id'")
        }
    }
}
