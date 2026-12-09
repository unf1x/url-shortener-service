package unf1x.url.shortener.generator

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShortCodeGeneratorTest {

    private val generator = ShortCodeGenerator()

    @Test
    fun shouldGenerateSixCharacters() {
        val code = generator.generate()

        assertEquals(6, code.length)
    }

    @Test
    fun shouldGenerateOnlyBase62Characters() {
        repeat(100) {
            val code = generator.generate()

            assertTrue(code.matches(Regex("[a-zA-Z0-9]+")))
        }
    }
}