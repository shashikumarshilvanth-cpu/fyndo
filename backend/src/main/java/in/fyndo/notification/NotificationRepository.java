package in.fyndo.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<AppNotification, UUID> {
    Page<AppNotification> findAllByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    long countByUserIdAndReadAtIsNull(UUID userId);
    Optional<AppNotification> findByIdAndUserId(UUID id, UUID userId);
    boolean existsByEventKey(String eventKey);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update AppNotification notification set notification.readAt = :now where notification.user.id = :userId and notification.readAt is null")
    int markAllReadByUserId(@Param("userId") UUID userId, @Param("now") java.time.Instant now);
}
