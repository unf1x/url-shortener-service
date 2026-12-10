package unf1x.url.shortener.service

import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

@Service
class LinkCacheService(
    private val redisTemplate: StringRedisTemplate
) {

    private val cacheTtl = Duration.ofHours(1)
    private val logger = LoggerFactory.getLogger(javaClass)

    fun get(code: String): String? {
        return try {
            redisTemplate.opsForValue().get("link:$code")
        } catch (e: DataAccessException) {
            logger.warn("Redis cache read failed", e)
            null
        }
    }

    fun put(code: String, url: String, expiresAt: Instant?) {
        val ttl = expiresAt?.let {
            minOf(cacheTtl, Duration.between(Instant.now(), it))
        } ?: cacheTtl

        if (ttl.toMillis() > 0) {
            try {
                redisTemplate.opsForValue()
                    .set("link:$code", url, ttl)
            } catch (e: DataAccessException) {
                logger.warn("Redis cache write failed", e)
            }
        }
    }

    fun delete(code: String) {
        redisTemplate.delete("link:$code")
    }
}