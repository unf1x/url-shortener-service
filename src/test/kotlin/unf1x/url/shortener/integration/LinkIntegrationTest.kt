package unf1x.url.shortener.integration

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.GenericContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.data.redis.core.StringRedisTemplate
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.jdbc.core.JdbcTemplate
import unf1x.url.shortener.service.ClickSyncService
import org.awaitility.Awaitility.await
import java.time.Duration

@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class LinkIntegrationTest {
    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var redisTemplate: StringRedisTemplate
    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var clickSyncService: ClickSyncService

    private val client = HttpClient.newHttpClient()

    @BeforeEach
    fun resetRateLimit() {
        val keys = redisTemplate.keys("rate-limit:*")

        if (keys.isNotEmpty()) {
            redisTemplate.delete(keys)
        }
    }

    private fun request(
        method: String,
        path: String,
        body: String? = null
    ): HttpResponse<String> {
        val publisher = if (body != null) {
            HttpRequest.BodyPublishers.ofString(body)
        } else {
            HttpRequest.BodyPublishers.noBody()
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:$port$path"))
            .header("Content-Type", "application/json")
            .method(method, publisher)
            .build()

        return client.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        )
    }

    private fun createLink(): String {
        val response = request(
            "POST",
            "/links",
            """{"url":"https://google.com","ttlDays":7}"""
        )

        assertEquals(201, response.statusCode())

        return JsonPath.read<String>(response.body(), "$.code")
    }

    companion object {

        @Container
        @JvmField
        val postgres = PostgreSQLContainer("postgres:17")

        @Container
        @JvmField
        val redis = GenericContainer<Nothing>("redis:7-alpine").apply {
            withExposedPorts(6379)
        }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)

            registry.add("spring.data.redis.host", redis::getHost)
            registry.add("spring.data.redis.port") {
                redis.getMappedPort(6379)
            }
        }
    }

    @Test
    fun contextLoads() {
    }

    @Test
    fun shouldCreateLink() {
        val code = createLink()

        assertEquals(6, code.length)
    }

    @Test
    fun shouldRejectInvalidUrl() {
        val response = request(
            "POST",
            "/links",
            """{"url":"hello"}"""
        )

        assertEquals(400, response.statusCode())
    }

    @Test
    fun shouldRedirect() {
        val code = createLink()

        val response = request("GET", "/$code")

        assertEquals(302, response.statusCode())

        assertEquals(
            "https://google.com",
            response.headers().firstValue("Location").orElse(null)
        )
    }

    @Test
    fun shouldReturnStats() {
        val code = createLink()

        val response = request("GET", "/links/$code/stats")

        assertEquals(200, response.statusCode())

        assertEquals(
            "https://google.com",
            JsonPath.read<String>(response.body(), "$.originalUrl")
        )

        assertEquals(
            0,
            JsonPath.read<Int>(response.body(), "$.clicks")
        )
    }

    @Test
    fun shouldDeleteLink() {
        val code = createLink()

        request("GET", "/$code")

        assertNotNull(
            redisTemplate.opsForValue().get("link:$code")
        )

        val response = request("DELETE", "/links/$code")

        assertEquals(204, response.statusCode())
        assertEquals(false, redisTemplate.hasKey("link:$code"))
        assertEquals(404, request("GET", "/$code").statusCode())
    }

    @Test
    fun shouldLimitRequests() {
        repeat(10) {
            createLink()
        }

        val response = request(
            "POST",
            "/links",
            """{"url":"https://google.com"}"""
        )

        assertEquals(429, response.statusCode())
    }

    @Test
    fun shouldRejectExpiredLink() {
        val code = createLink()

        jdbcTemplate.update(
            "UPDATE links SET expires_at = now() - interval '1 day' WHERE code = ?",
            code
        )

        val response = request("GET", "/$code")

        assertEquals(404, response.statusCode())
    }

    @Test
    fun shouldCountClicks() {
        val code = createLink()

        repeat(3) {
            assertEquals(302, request("GET", "/$code").statusCode())
        }

        val response = request("GET", "/links/$code/stats")

        assertEquals(200, response.statusCode())

        assertEquals(
            3,
            JsonPath.read<Int>(response.body(), "$.clicks")
        )
    }

    @Test
    fun shouldSyncClicksToPostgres() {
        val code = createLink()

        repeat(3) {
            assertEquals(302, request("GET", "/$code").statusCode())
        }

        clickSyncService.syncClicks()

        await().atMost(Duration.ofSeconds(5)).untilAsserted {
            val clicks = jdbcTemplate.queryForObject(
                "SELECT click_count FROM links WHERE code = ?",
                Long::class.javaObjectType,
                code
            )

            assertEquals(3L, clicks)
            assertEquals(false, redisTemplate.hasKey("clicks:$code"))
        }
    }
}