package unf1x.url.shortener.service

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

@Service
class LinkCacheService(
    private val redisTemplate: StringRedisTemplate
) {

    private val cacheTtl = Duration.ofHours(1)

    fun get(code: String): String? {
        return redisTemplate.opsForValue().get("link:$code")
    }

    fun put(code: String, url: String, expiresAt: Instant?) {
        val ttl = expiresAt?.let {
            minOf(cacheTtl, Duration.between(Instant.now(), it))
        } ?: cacheTtl

        if (ttl.toMillis() > 0) {
            redisTemplate.opsForValue().set("link:$code", url, ttl)
        }
    }

    fun delete(code: String) {
        redisTemplate.delete("link:$code")
    }
}