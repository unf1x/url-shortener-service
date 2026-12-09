package unf1x.url.shortener.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.hibernate.validator.constraints.URL

data class CreateLinkRequest(
    @field:URL(regexp = "https?://.+")
    @field:NotBlank
    val url: String,

    @field:Positive
    val ttlDays: Int? = null
)