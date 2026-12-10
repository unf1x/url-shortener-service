package unf1x.url.shortener.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import unf1x.url.shortener.service.LinkService
import java.net.URI
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag

@Tag(name = "Redirect", description = "URL redirection")
@RestController
class RedirectController(
    private val linkService: LinkService
) {

    @Operation(
        summary = "Redirect to the original URL",
        responses = [
            ApiResponse(responseCode = "302", description = "Redirect"),
            ApiResponse(responseCode = "404", description = "Link not found or expired")
        ]
    )
    @GetMapping("/{code}")
    fun redirect(@PathVariable code: String): ResponseEntity<Void> {
        val url = linkService.getOriginalUrl(code)

        return ResponseEntity.status(HttpStatus.FOUND)
            .location(URI.create(url))
            .build()
    }
}