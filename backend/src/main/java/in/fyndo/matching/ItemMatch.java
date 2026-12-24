package in.fyndo.matching;

import in.fyndo.report.FoundItem;
import in.fyndo.report.LostItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "item_matches", indexes = {
        @Index(name = "ix_item_matches_lost_status_score", columnList = "lost_report_id,status,confidence_score"),
        @Index(name = "ix_item_matches_found_status", columnList = "found_report_id,status")
}, uniqueConstraints = @UniqueConstraint(name = "uq_item_match_report_pair", columnNames = {"lost_report_id", "found_report_id"}))
public class ItemMatch {
    @Id private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lost_report_id", nullable = false)
    private LostItem lostReport;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "found_report_id", nullable = false)
    private FoundItem foundReport;

    @Column(name = "confidence_score", nullable = false)
    private int confidenceScore;

    @Column(name = "factor_scores", nullable = false, length = 2000)
    private String factorScores;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MatchStatus status = MatchStatus.POSSIBLE_MATCH;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ItemMatch() { }

    public ItemMatch(LostItem lostReport, FoundItem foundReport, MatchScore score) {
        this.id = UUID.randomUUID();
        this.lostReport = lostReport;
        this.foundReport = foundReport;
        this.confidenceScore = score.confidenceScore();
        this.factorScores = score.factorScoresJson();
        this.status = MatchStatus.POSSIBLE_MATCH;
    }

    public void refreshScore(MatchScore score) {
        this.confidenceScore = score.confidenceScore();
        this.factorScores = score.factorScoresJson();
    }

    public void setStatus(MatchStatus status) { this.status = status; }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public LostItem getLostReport() { return lostReport; }
    public FoundItem getFoundReport() { return foundReport; }
    public int getConfidenceScore() { return confidenceScore; }
    public String getFactorScores() { return factorScores; }
    public MatchStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
