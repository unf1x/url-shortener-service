package unf1x.url.shortener.entity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "links")
class LinkEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long?= null;
    @Column(name = "code", nullable = false, unique = true, length = 7)
    var code: String = ""
    @Column(name = "original_url", nullable = false)
    var originalUrl: String = "";
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now();
    @Column(name = "expires_at")
    var expiresAt: Instant? = null;
    @Column(name = "click_count", nullable = false)
    var clickCount: Long=0
}
