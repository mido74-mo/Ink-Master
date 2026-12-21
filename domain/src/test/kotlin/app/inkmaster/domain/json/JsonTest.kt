package app.inkmaster.domain.json

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonTest {

    @Test
    fun `parses nested objects arrays and escapes`() {
        val value = Json.parse(
            """{"a":[1,-2.5,true,false,null,"x\n\u4e00"],"b":{"c":"quote\"slash\\"}}"""
        )
        val obj = value.asObj()
        val arr = obj.objField("a").asArr()
        assertEquals(6, arr.items.size)
        assertEquals(1, arr.items[0].asInt())
        assertEquals(-2.5, arr.items[1].asNum(), 0.0)
        assertEquals(true, arr.items[2].asBool())
        assertEquals(false, arr.items[3].asBool())
        assertEquals(JsonValue.Null, arr.items[4])
        assertEquals("x\n一", arr.items[5].asStr())
        assertEquals("quote\"slash\\", obj.objField("b").strField("c"))
    }

    @Test
    fun `stringify then parse round trips`() {
        val original = jsonObject(
            "name" to JsonValue.Str("一\n\"quoted\""),
            "count" to JsonValue.Num(42.0),
            "pi" to JsonValue.Num(3.5),
            "ok" to JsonValue.Bool(true),
            "list" to jsonArray(listOf(JsonValue.Num(1.0), JsonValue.Str("二"), JsonValue.Null)),
            "nested" to jsonObject("k" to JsonValue.Str("v"))
        )
        val parsed = Json.parse(Json.stringify(original, pretty = true))
        assertEquals(original, parsed)
    }

    @Test
    fun `unicode glyphs are emitted verbatim`() {
        val text = Json.stringify(JsonValue.Str("永漢한"))
        assertTrue(text.contains("永漢한"))
    }

    @Test
    fun `trailing garbage fails`() {
        assertThrows(JsonParseException::class.java) { Json.parse("{} junk") }
    }

    @Test
    fun `duplicate keys fail`() {
        assertThrows(JsonParseException::class.java) { Json.parse("""{"a":1,"a":2}""") }
    }

    @Test
    fun `unterminated string fails`() {
        assertThrows(JsonParseException::class.java) { Json.parse("\"abc") }
    }

    @Test
    fun `bad number fails`() {
        assertThrows(JsonParseException::class.java) { Json.parse("01") }
        assertThrows(JsonParseException::class.java) { Json.parse("-") }
        assertThrows(JsonParseException::class.java) { Json.parse("1e") }
    }

    @Test
    fun `non finite stringify is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            Json.stringify(JsonValue.Num(Double.NaN))
        }
    }

    @Test
    fun `typed accessors report path on mismatch`() {
        val ex = assertThrows(JsonShapeException::class.java) {
            Json.parse("""{"a":"text"}""").intField("a")
        }
        assertTrue(ex.message!!.contains("$.a"))
    }
}
