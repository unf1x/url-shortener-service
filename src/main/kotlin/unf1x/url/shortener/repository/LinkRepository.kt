package unf1x.url.shortener.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import unf1x.url.shortener.entity.LinkEntity

@Repository
interface LinkRepository: JpaRepository<LinkEntity, Long>{
    fun findByCode(code: String): LinkEntity?
}
