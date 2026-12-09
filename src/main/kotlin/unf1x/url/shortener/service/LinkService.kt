package unf1x.url.shortener.service

import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import unf1x.url.shortener.entity.LinkEntity
import unf1x.url.shortener.generator.ShortCodeGenerator
import unf1x.url.shortener.repository.LinkRepository
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class LinkService(
    private val linkRepository: LinkRepository,
    private val shortCodeGenerator: ShortCodeGenerator
) {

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
}
