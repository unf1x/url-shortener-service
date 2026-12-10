package unf1x.url.shortener.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import unf1x.url.shortener.entity.LinkEntity

@Repository
interface LinkRepository: JpaRepository<LinkEntity, Long>{
    fun findByCode(code: String): LinkEntity?
    @Transactional
    @Modifying
    @Query("""
    UPDATE LinkEntity l
    SET l.clickCount = l.clickCount + :amount
    WHERE l.code = :code
""")
    fun incrementClicks(
        @Param("code") code: String,
        @Param("amount") amount: Long
    ): Int
}
