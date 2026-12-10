package unf1x.url.shortener.controller


import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import unf1x.url.shortener.dto.CreateLinkRequest
import unf1x.url.shortener.dto.CreateLinkResponse
import unf1x.url.shortener.dto.LinkStatsResponse
import unf1x.url.shortener.service.LinkService
import unf1x.url.shortener.service.RateLimitService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag

@Tag(name = "Links", description = "Short link management")
@RestController
@RequestMapping("/links")
class LinkController(
    private val linkService: LinkService,
    private val rateLimitService: RateLimitService
) {
    @Operation(
        summary = "Create a short link",
        responses = [
            ApiResponse(responseCode = "201", description = "Link created"),
            ApiResponse(responseCode = "400", description = "Invalid request"),
            ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
            ApiResponse(responseCode = "503", description = "Redis unavailable")
        ]
    )
    @PostMapping
    fun createShortLink(
        @Valid @RequestBody request: CreateLinkRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<CreateLinkResponse> {

        if (!rateLimitService.isAllowed(httpRequest.remoteAddr)) {
            throw ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS)
        }

        val linkEntity = linkService.createLink(request.url, request.ttlDays)
        val code = linkEntity.code
        val shortUrl = "http://localhost:8081/$code"

        val createLinkResponse = CreateLinkResponse(code, shortUrl)

        return ResponseEntity(createLinkResponse, HttpStatus.CREATED)
    }

    @Operation(
        summary = "Get link statistics",
        responses = [
            ApiResponse(responseCode = "200", description = "Statistics returned"),
            ApiResponse(responseCode = "404", description = "Link not found")
        ]
    )
    @GetMapping("/{code}/stats")
    fun getStats(@PathVariable code: String): LinkStatsResponse {
        return linkService.getStats(code)
    }

    @Operation(
        summary = "Delete a short link",
        responses = [
            ApiResponse(responseCode = "204", description = "Link deleted"),
            ApiResponse(responseCode = "404", description = "Link not found"),
            ApiResponse(responseCode = "503", description = "Redis unavailable")
        ]
    )
    @DeleteMapping("/{code}")
    fun deleteLink(@PathVariable code: String): ResponseEntity<Void> {
        linkService.deleteLink(code)

        return ResponseEntity.noContent().build()
    }
}