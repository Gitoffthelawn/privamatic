package com.techtrest.privamatic.data.scanner

import com.techtrest.privamatic.data.model.TrackerCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Checks the bundled Exodus Privacy tracker list (`assets/trackers.json`), so a list update
 * that [SdkScanner] can't read fails here and not in a user's scan.
 *
 * [SdkScanner] builds no regex: it splits `code_signature` at `|` and compares each part with
 * the start of a class name. Exodus itself treats the field as a regex, so both are checked.
 * Unit tests run with the module directory as working directory.
 */
class TrackersAssetTest {

    private val trackers: Map<String, Map<*, *>> by lazy {
        val root = JsonReader(File("src/main/assets/trackers.json").readText()).read() as Map<*, *>
        assertEquals(setOf("trackers"), root.keys)
        (root["trackers"] as Map<*, *>).entries.associate { (id, tracker) -> id as String to tracker as Map<*, *> }
    }

    private fun failing(problem: (Map<*, *>) -> Boolean): List<String> =
        trackers.filterValues(problem).map { (id, tracker) -> "$id ${tracker["name"]}" }

    @Test
    fun `the list is not empty`() {
        assertTrue(trackers.isNotEmpty())
    }

    @Test
    fun `every tracker has a name`() {
        assertEquals(emptyList<String>(), failing { (it["name"] as? String).isNullOrBlank() })
    }

    @Test
    fun `every tracker has a code_signature string, which may be empty`() {
        assertEquals(emptyList<String>(), failing { it["code_signature"] !is String })
    }

    @Test
    fun `every code_signature compiles as a regex`() {
        assertEquals(emptyList<String>(), failing {
            try {
                Pattern.compile(it["code_signature"] as String)
                false
            } catch (_: PatternSyntaxException) {
                true
            }
        })
    }

    @Test
    fun `every signature part is a plain class name prefix, as SdkScanner compares it`() {
        val plainPrefix = Regex("""[\w.$-]+""")
        assertEquals(emptyList<String>(), failing { tracker ->
            (tracker["code_signature"] as String).split('|').map { it.trim() }
                .any { it.isNotEmpty() && !plainPrefix.matches(it) }
        })
    }

    @Test
    fun `every category label is known`() {
        assertEquals(emptyList<String>(), failing { tracker ->
            (tracker["categories"] as List<*>).any { TrackerCategory.fromJsonName(it as String) == null }
        })
    }

    /** Minimal strict JSON reader: Android's `org.json` is only a stub in JVM unit tests. */
    private class JsonReader(private val text: String) {
        private var pos = 0

        fun read(): Any? = value().also {
            skipSpace()
            check(pos == text.length) { "Unexpected text at $pos" }
        }

        private fun value(): Any? {
            skipSpace()
            return when (text[pos]) {
                '{' -> buildMap {
                    items('}') {
                        val key = string()
                        expect(':')
                        check(put(key, value()) == null) { "Duplicate key $key" }
                    }
                }
                '[' -> buildList { items(']') { add(value()) } }
                '"' -> string()
                else -> literal()
            }
        }

        private fun items(end: Char, item: () -> Unit) {
            pos++
            skipSpace()
            if (text[pos] == end) {
                pos++
                return
            }
            while (true) {
                item()
                skipSpace()
                if (text[pos] == end) {
                    pos++
                    return
                }
                expect(',')
            }
        }

        private fun string(): String {
            expect('"')
            return buildString {
                while (text[pos] != '"') {
                    val c = text[pos++]
                    if (c != '\\') {
                        append(c)
                        continue
                    }
                    when (val escaped = text[pos++]) {
                        '"', '\\', '/' -> append(escaped)
                        'b' -> append('\b')
                        'f' -> append('\u000C')
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        'u' -> {
                            append(text.substring(pos, pos + 4).toInt(16).toChar())
                            pos += 4
                        }
                        else -> error("Bad escape \\$escaped at $pos")
                    }
                }
                pos++
            }
        }

        private fun literal(): Any? {
            val start = pos
            while (pos < text.length && (text[pos].isLetterOrDigit() || text[pos] in "+-.")) pos++
            val word = text.substring(start, pos)
            return when (word) {
                "true" -> true
                "false" -> false
                "null" -> null
                else -> word.toDouble()
            }
        }

        private fun expect(c: Char) {
            skipSpace()
            check(text[pos] == c) { "Expected $c at $pos" }
            pos++
        }

        private fun skipSpace() {
            while (pos < text.length && text[pos] in " \t\r\n") pos++
        }
    }
}
