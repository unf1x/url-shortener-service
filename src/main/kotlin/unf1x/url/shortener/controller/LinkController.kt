package unf1x.url.shortener.controller


import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import unf1x.url.shortener.dto.CreateLinkRequest
import unf1x.url.shortener.dto.CreateLinkResponse
import unf1x.url.shortener.service.LinkService


@RestController
@RequestMapping("/links")
class LinkController(
    private val linkService: LinkService
) {
    @PostMapping
    fun createShortLink(
        @Valid @RequestBody request: CreateLinkRequest
    ): ResponseEntity<CreateLinkResponse> {
        val linkEntity = linkService.createLink(request.url, request.ttlDays)
        val code = linkEntity.code
        val shortUrl = "http://localhost:8081/$code"
        val createLinkResponse = CreateLinkResponse(code, shortUrl)
        return ResponseEntity(createLinkResponse, HttpStatus.CREATED)
    }
}