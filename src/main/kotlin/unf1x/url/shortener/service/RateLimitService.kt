package unf1x.url.shortener.service

import org.springframework.dao.DataAccessException
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import org.springframework.stereotype.Service

@Service
class RateLimitService(
    private val redisTemplate: StringRedisTemplate
) {

    private val script = DefaultRedisScript(
        """
        local count = redis.call('INCR', KEYS[1])

        if count == 1 then
            redis.call('EXPIRE', KEYS[1], 60)
        end

        return count
        """.trimIndent(),
        Long::class.javaObjectType
    )

    fun isAllowed(ip: String): Boolean {
        val count = try {
            redisTemplate.execute(
                script,
                listOf("rate-limit:$ip")
            )
        } catch (e: DataAccessException) {
            throw ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Redis unavailable",
                e
            )
        }

        return count <= 10
    }
}