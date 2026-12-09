import jakarta.validation.Validation
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import unf1x.url.shortener.dto.CreateLinkRequest

class CreateLinkRequestTest {

    @Test
    fun shouldAcceptValidUrl() {
        assertTrue(isValid(CreateLinkRequest("https://google.com", 7)))
    }

    @Test
    fun shouldRejectInvalidUrl() {
        assertTrue(!isValid(CreateLinkRequest("hello")))
    }

    @Test
    fun shouldRejectEmptyUrl() {
        assertTrue(!isValid(CreateLinkRequest("")))
    }

    @Test
    fun shouldRejectUnsupportedProtocol() {
        assertTrue(!isValid(CreateLinkRequest("ftp://example.com")))
    }

    @Test
    fun shouldRejectNegativeTtl() {
        assertTrue(!isValid(CreateLinkRequest("https://google.com", -5)))
    }

    @Test
    fun shouldRejectZeroTtl() {
        assertTrue(!isValid(CreateLinkRequest("https://google.com", 0)))
    }

    @Test
    fun shouldAcceptMissingTtl() {
        assertTrue(isValid(CreateLinkRequest("https://google.com")))
    }

    private fun isValid(request: CreateLinkRequest): Boolean {
        return Validation.buildDefaultValidatorFactory().use { factory ->
            factory.validator.validate(request).isEmpty()
        }
    }
}