package app.inkmaster.domain.json

/**
 * Minimal dependency-free JSON model, parser and writer for the domain module.
 * The domain module must stay Android-free, so third-party JSON libraries are not used here.
 */
sealed interface JsonValue {
    data object Null : JsonValue
    data class Bool(val value: Boolean) : JsonValue
    data class Num(val value: Double) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Obj(val fields: Map<String, JsonValue>) : JsonValue
}

class JsonParseException(message: String) : IllegalArgumentException(message)

/** Strict recursive-descent JSON parser (RFC 8259 subset sufficient for app assets). */
object Json {

    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) throw JsonParseException("Trailing content at offset ${parser.pos}")
        return value
    }

    fun stringify(value: JsonValue, pretty: Boolean = false): String {
        val sb = StringBuilder()
        write(sb, value, pretty, 0)
        return sb.toString()
    }

    private fun write(sb: StringBuilder, value: JsonValue, pretty: Boolean, depth: Int) {
        when (value) {
            JsonValue.Null -> sb.append("null")
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            is JsonValue.Num -> sb.append(formatNumber(value.value))
            is JsonValue.Str -> writeString(sb, value.value)
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append('[')
                if (pretty) sb.append('\n')
                value.items.forEachIndexed { i, item ->
                    if (pretty) indent(sb, depth + 1)
                    write(sb, item, pretty, depth + 1)
                    if (i != value.items.lastIndex) sb.append(',')
                    if (pretty) sb.append('\n')
                }
                if (pretty) indent(sb, depth)
                sb.append(']')
            }
            is JsonValue.Obj -> {
                if (value.fields.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append('{')
                if (pretty) sb.append('\n')
                val entries = value.fields.entries.toList()
                entries.forEachIndexed { i, (k, v) ->
                    if (pretty) indent(sb, depth + 1)
                    writeString(sb, k)
                    sb.append(if (pretty) ": " else ":")
                    write(sb, v, pretty, depth + 1)
                    if (i != entries.lastIndex) sb.append(',')
                    if (pretty) sb.append('\n')
                }
                if (pretty) indent(sb, depth)
                sb.append('}')
            }
        }
    }

    private fun indent(sb: StringBuilder, depth: Int) {
        repeat(depth) { sb.append("  ") }
    }

    private fun formatNumber(d: Double): String {
        require(d.isFinite()) { "JSON cannot encode non-finite numbers" }
        if (d == 0.0) return "0"
        val asLong = d.toLong()
        if (asLong.toDouble() == d && kotlin.math.abs(d) < 9.0e15) return asLong.toString()
        return d.toString()
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch < ' ') {
                    sb.append("\\u")
                    sb.append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val text: String) {
        var pos: Int = 0
            private set

        fun atEnd(): Boolean = pos >= text.length

        fun skipWhitespace() {
            while (pos < text.length && text[pos] in " \t\n\r") pos++
        }

        fun parseValue(): JsonValue {
            if (atEnd()) throw JsonParseException("Unexpected end of input")
            return when (val c = text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.Str(parseString())
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> if (c == '-' || c in '0'..'9') parseNumber() else {
                    throw JsonParseException("Unexpected character '$c' at offset $pos")
                }
            }
        }

        private fun parseObject(): JsonValue.Obj {
            expect('{')
            skipWhitespace()
            val fields = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                pos++
                return JsonValue.Obj(fields)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw JsonParseException("Expected string key at offset $pos")
                val key = parseString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                if (fields.containsKey(key)) throw JsonParseException("Duplicate key '$key' at offset $pos")
                fields[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JsonValue.Obj(fields)
                    }
                    else -> throw JsonParseException("Expected ',' or '}' at offset $pos")
                }
            }
        }

        private fun parseArray(): JsonValue.Arr {
            expect('[')
            skipWhitespace()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                pos++
                return JsonValue.Arr(items)
            }
            while (true) {
                skipWhitespace()
                items.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JsonValue.Arr(items)
                    }
                    else -> throw JsonParseException("Expected ',' or ']' at offset $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonParseException("Unterminated string")
                val c = text[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw JsonParseException("Unterminated escape")
                        when (val e = text[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > text.length) throw JsonParseException("Bad unicode escape")
                                val hex = text.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw JsonParseException("Bad unicode escape '\\u$hex'")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw JsonParseException("Unknown escape '\\$e'")
                        }
                    }
                    else -> {
                        if (c < ' ') throw JsonParseException("Unescaped control character in string")
                        sb.append(c)
                    }
                }
            }
        }

        private fun parseNumber(): JsonValue.Num {
            val start = pos
            if (peek() == '-') pos++
            if (atEnd()) throw JsonParseException("Bad number at offset $start")
            if (peek() == '0') {
                pos++
            } else if (peek() in '1'..'9') {
                while (!atEnd() && text[pos] in '0'..'9') pos++
            } else {
                throw JsonParseException("Bad number at offset $start")
            }
            if (!atEnd() && text[pos] == '.') {
                pos++
                if (atEnd() || text[pos] !in '0'..'9') throw JsonParseException("Bad fraction at offset $start")
                while (!atEnd() && text[pos] in '0'..'9') pos++
            }
            if (!atEnd() && (text[pos] == 'e' || text[pos] == 'E')) {
                pos++
                if (!atEnd() && (text[pos] == '+' || text[pos] == '-')) pos++
                if (atEnd() || text[pos] !in '0'..'9') throw JsonParseException("Bad exponent at offset $start")
                while (!atEnd() && text[pos] in '0'..'9') pos++
            }
            val raw = text.substring(start, pos)
            val parsed = raw.toDoubleOrNull() ?: throw JsonParseException("Bad number '$raw'")
            if (!parsed.isFinite()) throw JsonParseException("Non-finite number '$raw'")
            return JsonValue.Num(parsed)
        }

        private fun parseBoolean(): JsonValue.Bool = when {
            text.startsWith("true", pos) -> {
                pos += 4
                JsonValue.Bool(true)
            }
            text.startsWith("false", pos) -> {
                pos += 5
                JsonValue.Bool(false)
            }
            else -> throw JsonParseException("Bad literal at offset $pos")
        }

        private fun parseNull(): JsonValue.Null {
            if (!text.startsWith("null", pos)) throw JsonParseException("Bad literal at offset $pos")
            pos += 4
            return JsonValue.Null
        }

        private fun peek(): Char? = if (pos < text.length) text[pos] else null

        private fun expect(c: Char) {
            if (atEnd() || text[pos] != c) throw JsonParseException("Expected '$c' at offset $pos")
            pos++
        }
    }
}

// --- Typed access helpers -------------------------------------------------

class JsonShapeException(message: String) : IllegalArgumentException(message)

fun JsonValue.asObj(path: String = "$"): JsonValue.Obj =
    this as? JsonValue.Obj ?: throw JsonShapeException("$path: expected object")

fun JsonValue.asArr(path: String = "$"): JsonValue.Arr =
    this as? JsonValue.Arr ?: throw JsonShapeException("$path: expected array")

fun JsonValue.asStr(path: String = "$"): String =
    (this as? JsonValue.Str)?.value ?: throw JsonShapeException("$path: expected string")

fun JsonValue.asNum(path: String = "$"): Double =
    (this as? JsonValue.Num)?.value ?: throw JsonShapeException("$path: expected number")

fun JsonValue.asFloat(path: String = "$"): Float = asNum(path).toFloat()

fun JsonValue.asInt(path: String = "$"): Int {
    val d = asNum(path)
    if (d % 1.0 != 0.0 || d < Int.MIN_VALUE || d > Int.MAX_VALUE) {
        throw JsonShapeException("$path: expected integer")
    }
    return d.toInt()
}

fun JsonValue.asLong(path: String = "$"): Long {
    val d = asNum(path)
    if (d % 1.0 != 0.0 || d < Long.MIN_VALUE.toDouble() || d > Long.MAX_VALUE.toDouble()) {
        throw JsonShapeException("$path: expected long integer")
    }
    return d.toLong()
}

fun JsonValue.asBool(path: String = "$"): Boolean =
    (this as? JsonValue.Bool)?.value ?: throw JsonShapeException("$path: expected boolean")

fun JsonValue.objField(key: String, path: String = "$"): JsonValue =
    asObj(path).fields[key] ?: throw JsonShapeException("$path: missing required field '$key'")

fun JsonValue.optField(key: String): JsonValue? = (this as? JsonValue.Obj)?.fields?.get(key)

fun JsonValue.strField(key: String, path: String = "$"): String = objField(key, path).asStr("$path.$key")
fun JsonValue.optStrField(key: String, path: String = "$"): String? =
    optField(key)?.takeUnless { it is JsonValue.Null }?.asStr("$path.$key")

fun JsonValue.numField(key: String, path: String = "$"): Double = objField(key, path).asNum("$path.$key")
fun JsonValue.intField(key: String, path: String = "$"): Int = objField(key, path).asInt("$path.$key")
fun JsonValue.optIntField(key: String, path: String = "$", default: Int): Int =
    optField(key)?.takeUnless { it is JsonValue.Null }?.asInt("$path.$key") ?: default
fun JsonValue.longField(key: String, path: String = "$"): Long = objField(key, path).asLong("$path.$key")
fun JsonValue.optLongField(key: String, path: String = "$", default: Long): Long =
    optField(key)?.takeUnless { it is JsonValue.Null }?.asLong("$path.$key") ?: default
fun JsonValue.boolField(key: String, path: String = "$"): Boolean = objField(key, path).asBool("$path.$key")
fun JsonValue.optBoolField(key: String, path: String = "$", default: Boolean): Boolean =
    optField(key)?.takeUnless { it is JsonValue.Null }?.asBool("$path.$key") ?: default
fun JsonValue.arrField(key: String, path: String = "$"): JsonValue.Arr = objField(key, path).asArr("$path.$key")

fun JsonValue.optArrField(key: String, path: String = "$"): List<JsonValue> =
    optField(key)?.takeUnless { it is JsonValue.Null }?.asArr("$path.$key")?.items ?: emptyList()

fun JsonValue.optStrListField(key: String, path: String = "$"): List<String> =
    optArrField(key, path).mapIndexed { i, v -> v.asStr("$path.$key[$i]") }

fun jsonObject(vararg pairs: Pair<String, JsonValue>): JsonValue.Obj =
    JsonValue.Obj(linkedMapOf(*pairs))

fun jsonArray(items: Iterable<JsonValue>): JsonValue.Arr = JsonValue.Arr(items.toList())

fun jsonOf(value: String?): JsonValue = if (value == null) JsonValue.Null else JsonValue.Str(value)
fun jsonOf(value: Int): JsonValue = JsonValue.Num(value.toDouble())
fun jsonOf(value: Long): JsonValue = JsonValue.Num(value.toDouble())
fun jsonOf(value: Float): JsonValue = JsonValue.Num(value.toDouble())
fun jsonOf(value: Boolean): JsonValue = JsonValue.Bool(value)
