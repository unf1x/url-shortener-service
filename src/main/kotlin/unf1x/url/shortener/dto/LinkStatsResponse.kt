package unf1x.url.shortener.dto

import java.time.Instant

data class LinkStatsResponse(
    val originalUrl: String,
    val createdAt: Instant,
    val clicks: Long
)