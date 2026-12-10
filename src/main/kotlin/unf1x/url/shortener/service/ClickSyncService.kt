package unf1x.url.shortener.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import unf1x.url.shortener.repository.LinkRepository

@Service
class ClickSyncService(
    private val clickCounterService: ClickCounterService,
    private val linkRepository: LinkRepository
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedDelay = 30_000)
    fun syncClicks() {
        for (code in clickCounterService.getCodes()) {
            val clicks = clickCounterService.drain(code)

            if (clicks == 0L) {
                continue
            }

            try {
                linkRepository.incrementClicks(code, clicks)
            } catch (e: Exception) {
                clickCounterService.restore(code, clicks)
                logger.error("Failed to sync clicks for $code", e)
            }
        }
    }
}