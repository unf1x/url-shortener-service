package unf1x.url.shortener.service

import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import unf1x.url.shortener.dto.LinkStatsResponse
import unf1x.url.shortener.entity.LinkEntity
import unf1x.url.shortener.generator.ShortCodeGenerator
import unf1x.url.shortener.repository.LinkRepository
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.slf4j.LoggerFactory

@Service
class LinkService(
    private val linkRepository: LinkRepository,
    private val shortCodeGenerator: ShortCodeGenerator,
    private val linkCacheService: LinkCacheService,
    private val clickCounterService: ClickCounterService
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun createLink(url: String, ttlDays: Int?): LinkEntity {
        val expiresAt = ttlDays?.let { days ->
            Instant.now().plus(days.toLong(), ChronoUnit.DAYS)
        }
        repeat(5) {
            val linkEntity = LinkEntity()
            linkEntity.originalUrl = url
            linkEntity.code = shortCodeGenerator.generate()
            linkEntity.expiresAt = expiresAt

            try {
                return linkRepository.saveAndFlush(linkEntity)
            } catch (e: DataIntegrityViolationException) {
                val cause = e.cause

                if (cause !is ConstraintViolationException ||
                    cause.constraintName != "links_code_key"
                ) {
                    throw e
                }
            }
        }

        throw IllegalStateException("Failed to generate unique code")
    }

    fun getOriginalUrl(code: String): String {
        val cachedUrl = linkCacheService.get(code)

        if (cachedUrl != null) {
            registerClick(code)
            return cachedUrl
        }

        val link = linkRepository.findByCode(code)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

        if (link.expiresAt?.isAfter(Instant.now()) == false) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND)
        }

        linkCacheService.put(code, link.originalUrl, link.expiresAt)
        registerClick(code)

        return link.originalUrl
    }

    fun getStats(code: String): LinkStatsResponse {
        val link = linkRepository.findByCode(code)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

        val redisClicks = try {
            clickCounterService.getClicks(code)
        } catch (e: DataAccessException) {
            0L
        }

        return LinkStatsResponse(
            originalUrl = link.originalUrl,
            createdAt = link.createdAt,
            clicks = link.clickCount + redisClicks
        )
    }
    fun deleteLink(code: String) {
        val link = linkRepository.findByCode(code)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

        try {
            linkCacheService.delete(code)
        } catch (e: DataAccessException) {
            throw ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Redis unavailable",
                e
            )
        }

        linkRepository.delete(link)

        try {
            clickCounterService.delete(code)
        } catch (e: DataAccessException) {
            logger.warn("Failed to delete click counter for $code", e)
        }
    }
    private fun registerClick(code: String) {
        try {
            clickCounterService.increment(code)
        } catch (e: DataAccessException) {
            linkRepository.incrementClicks(code, 1L)
        }
    }
}
