package app.inkmaster.domain.progress

import app.inkmaster.domain.json.Json
import app.inkmaster.domain.json.JsonShapeException
import app.inkmaster.domain.json.JsonValue
import app.inkmaster.domain.json.arrField
import app.inkmaster.domain.json.boolField
import app.inkmaster.domain.json.intField
import app.inkmaster.domain.json.jsonArray
import app.inkmaster.domain.json.jsonObject
import app.inkmaster.domain.json.longField
import app.inkmaster.domain.json.numField
import app.inkmaster.domain.json.objField
import app.inkmaster.domain.json.strField
import app.inkmaster.domain.language.LanguageId

const val PROGRESS_SCHEMA_VERSION: Int = 1

class UnsupportedSchemaVersionException(
    val found: Int,
    val expected: Int = PROGRESS_SCHEMA_VERSION
) : IllegalArgumentException("Unsupported progress schema version $found (expected $expected)")

class ProgressValidationException(message: String) : IllegalArgumentException(message)

/** A versioned, self-describing export of all learner progress. */
data class ProgressArchive(
    val schemaVersion: Int = PROGRESS_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val appVersion: String,
    val items: List<CharacterProgress>
)

/**
 * Serializes progress for backup/restore. Progress is keyed by stable content IDs and
 * language; it never references database row numbers, so imports survive content upgrades.
 */
object ProgressCodec {

    fun encode(archive: ProgressArchive): String {
        require(archive.schemaVersion == PROGRESS_SCHEMA_VERSION) {
            "Can only encode schema version $PROGRESS_SCHEMA_VERSION"
        }
        val root = jsonObject(
            "schemaVersion" to JsonValue.Num(archive.schemaVersion.toDouble()),
            "exportedAtMillis" to JsonValue.Num(archive.exportedAtMillis.toDouble()),
            "appVersion" to JsonValue.Str(archive.appVersion),
            "items" to jsonArray(archive.items.map { encodeItem(it) })
        )
        return Json.stringify(root, pretty = true)
    }

    fun decode(text: String): ProgressArchive {
        val root = Json.parse(text)
        val schemaValue = root.objField("schemaVersion", "$.archive")
        val schema = (schemaValue as? JsonValue.Num)?.value
            ?: throw JsonShapeException("$.archive.schemaVersion: expected number")
        val schemaVersion = schema.toInt()
        if (schema % 1.0 != 0.0 || schemaVersion != PROGRESS_SCHEMA_VERSION) {
            throw UnsupportedSchemaVersionException(
                found = if (schema % 1.0 == 0.0) schemaVersion else -1
            )
        }
        val exportedAt = root.longField("exportedAtMillis", "$.archive")
        val appVersion = root.strField("appVersion", "$.archive")
        val items = root.arrField("items", "$.archive").items.mapIndexed { i, item ->
            decodeItem(item, "$.archive.items[$i]")
        }
        val seen = HashSet<String>()
        for (item in items) {
            if (!seen.add(item.contentId)) {
                throw ProgressValidationException("Duplicate progress entry for '${item.contentId}'")
            }
        }
        return ProgressArchive(
            schemaVersion = PROGRESS_SCHEMA_VERSION,
            exportedAtMillis = exportedAt,
            appVersion = appVersion,
            items = items
        )
    }

    private fun encodeItem(p: CharacterProgress): JsonValue = jsonObject(
        "contentId" to JsonValue.Str(p.contentId),
        "language" to JsonValue.Str(p.language.code),
        "bestScore" to JsonValue.Num(p.bestScore.toDouble()),
        "lastScore" to JsonValue.Num(p.lastScore.toDouble()),
        "attempts" to JsonValue.Num(p.attempts.toDouble()),
        "mastered" to JsonValue.Bool(p.mastered),
        "masteryStreak" to JsonValue.Num(p.masteryStreak.toDouble()),
        "intervalIndex" to JsonValue.Num(p.intervalIndex.toDouble()),
        "dueAtMillis" to JsonValue.Num(p.dueAtMillis.toDouble()),
        "lastPracticedMillis" to JsonValue.Num(p.lastPracticedMillis.toDouble())
    )

    private fun decodeItem(value: JsonValue, path: String): CharacterProgress {
        val contentId = value.strField("contentId", path)
        if (contentId.isBlank()) throw ProgressValidationException("$path.contentId must not be blank")
        val languageCode = value.strField("language", path)
        val language = LanguageId.entries.firstOrNull { it.code == languageCode }
            ?: throw ProgressValidationException("$path.language: unknown language '$languageCode'")
        val bestScore = value.numField("bestScore", path).toFloat()
        val lastScore = value.numField("lastScore", path).toFloat()
        if (bestScore !in 0f..100f || bestScore.isNaN()) {
            throw ProgressValidationException("$path.bestScore must be within 0..100")
        }
        if (lastScore !in 0f..100f || lastScore.isNaN()) {
            throw ProgressValidationException("$path.lastScore must be within 0..100")
        }
        val attempts = value.intField("attempts", path)
        val masteryStreak = value.intField("masteryStreak", path)
        val intervalIndex = value.intField("intervalIndex", path)
        val dueAt = value.longField("dueAtMillis", path)
        val lastPracticed = value.longField("lastPracticedMillis", path)
        if (attempts < 0) throw ProgressValidationException("$path.attempts must be non-negative")
        if (masteryStreak < 0) throw ProgressValidationException("$path.masteryStreak must be non-negative")
        if (intervalIndex !in ReviewScheduler.intervalsDays.indices) {
            throw ProgressValidationException("$path.intervalIndex is out of range")
        }
        if (dueAt < 0L || lastPracticed < 0L) {
            throw ProgressValidationException("$path timestamps must be non-negative")
        }
        return CharacterProgress(
            contentId = contentId,
            language = language,
            bestScore = bestScore,
            lastScore = lastScore,
            attempts = attempts,
            mastered = value.boolField("mastered", path),
            masteryStreak = masteryStreak,
            intervalIndex = intervalIndex,
            dueAtMillis = dueAt,
            lastPracticedMillis = lastPracticed
        )
    }
}
