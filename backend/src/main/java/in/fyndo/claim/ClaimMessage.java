package in.fyndo.claim;

import in.fyndo.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claim_messages", indexes = @Index(name = "ix_claim_messages_claim_created", columnList = "claim_id,created_at"))
public class ClaimMessage {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "claim_id", nullable = false) private OwnershipClaim claim;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sender_id", nullable = false) private AppUser sender;
    @Column(nullable = false, length = 2000) private String body;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected ClaimMessage() { }
    public ClaimMessage(OwnershipClaim claim, AppUser sender, String body) {
        this.id = UUID.randomUUID(); this.claim = claim; this.sender = sender; this.body = body.trim();
    }
    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public OwnershipClaim getClaim() { return claim; }
    public AppUser getSender() { return sender; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
