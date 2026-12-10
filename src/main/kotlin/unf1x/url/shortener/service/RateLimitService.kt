package unf1x.url.shortener.service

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
        val count = redisTemplate.execute(
            script,
            listOf("rate-limit:$ip")
        )

        return count <= 10
    }
}