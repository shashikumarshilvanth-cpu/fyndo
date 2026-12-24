package in.fyndo.claim;

import java.time.Instant;
import java.util.UUID;

public record ClaimMessageResponse(UUID id, UUID senderId, String senderName, String body, Instant createdAt) {
    public static ClaimMessageResponse from(ClaimMessage message) {
        return new ClaimMessageResponse(message.getId(), message.getSender().getId(),
                message.getSender().getFullName(), message.getBody(), message.getCreatedAt());
    }
}
