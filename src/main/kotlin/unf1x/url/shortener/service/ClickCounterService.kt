package unf1x.url.shortener.service

import org.springframework.data.redis.core.ScanOptions
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service

@Service
class ClickCounterService(
    private val redisTemplate: StringRedisTemplate
) {

    fun increment(code: String) {
        redisTemplate.opsForValue().increment("clicks:$code")
    }

    fun getClicks(code: String): Long {
        return redisTemplate.opsForValue()
            .get("clicks:$code")?.toLong() ?: 0L
    }

    fun delete(code: String) {
        redisTemplate.delete("clicks:$code")
    }
    fun getCodes(): List<String> {
        val options = ScanOptions.scanOptions()
            .match("clicks:*")
            .build()

        return redisTemplate.scan(options).use { cursor ->
            cursor.asSequence()
                .map { it.removePrefix("clicks:") }
                .toList()
        }
    }

    fun drain(code: String): Long {
        return redisTemplate.opsForValue()
            .getAndDelete("clicks:$code")?.toLong() ?: 0L
    }

    fun restore(code: String, amount: Long) {
        redisTemplate.opsForValue()
            .increment("clicks:$code", amount)
    }
}