package in.fyndo.claim;

import in.fyndo.matching.ItemMatch;
import in.fyndo.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ownership_claims", indexes = {
        @Index(name = "ix_claims_submitted_created", columnList = "submitted_by_id,created_at"),
        @Index(name = "ix_claims_status_created", columnList = "status,created_at")
}, uniqueConstraints = @UniqueConstraint(name = "uq_claim_match", columnNames = "match_id"))
public class OwnershipClaim {
    @Id private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private ItemMatch match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by_id", nullable = false)
    private AppUser submittedBy;

    @Column(name = "unique_mark", nullable = false, length = 1000)
    private String uniqueMark;

    @Column(name = "item_contents", length = 1000)
    private String itemContents;

    @Column(name = "additional_information", length = 1500)
    private String additionalInformation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected OwnershipClaim() { }

    public OwnershipClaim(ItemMatch match, AppUser submittedBy, String uniqueMark, String itemContents, String additionalInformation) {
        this.id = UUID.randomUUID(); this.match = match; this.submittedBy = submittedBy;
        this.uniqueMark = uniqueMark.trim(); this.itemContents = clean(itemContents);
        this.additionalInformation = clean(additionalInformation); this.status = ClaimStatus.SUBMITTED;
    }

    public void decide(ClaimStatus status, String note) {
        this.status = status; this.reviewNote = clean(note); this.reviewedAt = Instant.now();
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public UUID getId() { return id; }
    public ItemMatch getMatch() { return match; }
    public AppUser getSubmittedBy() { return submittedBy; }
    public String getUniqueMark() { return uniqueMark; }
    public String getItemContents() { return itemContents; }
    public String getAdditionalInformation() { return additionalInformation; }
    public ClaimStatus getStatus() { return status; }
    public String getReviewNote() { return reviewNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
}
