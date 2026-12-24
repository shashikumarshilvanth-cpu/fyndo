package in.fyndo.notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, NotificationType type, String title, String message,
                                  String targetPath, boolean read, Instant createdAt) {
    public static NotificationResponse from(AppNotification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getTitle(),
                notification.getMessage(), notification.getTargetPath(), notification.getReadAt() != null, notification.getCreatedAt());
    }
}
