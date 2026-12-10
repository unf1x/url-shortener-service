package unf1x.url.shortener.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import unf1x.url.shortener.service.LinkService
import java.net.URI

@RestController
class RedirectController(
    private val linkService: LinkService
) {

    @GetMapping("/{code}")
    fun redirect(@PathVariable code: String): ResponseEntity<Void> {
        val url = linkService.getOriginalUrl(code)

        return ResponseEntity.status(HttpStatus.FOUND)
            .location(URI.create(url))
            .build()
    }
}