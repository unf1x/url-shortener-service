package unf1x.url.shortener.dto

data class CreateLinkResponse(
    val code: String,
    val shortUrl: String
)