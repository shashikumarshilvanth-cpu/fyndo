package in.fyndo.matching;

import in.fyndo.report.FoundItem;
import in.fyndo.report.LostItem;
import in.fyndo.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dismissed_matches", uniqueConstraints = @UniqueConstraint(name = "uq_dismissed_match_owner_pair", columnNames = {"owner_id", "lost_report_id", "found_report_id"}))
public class DismissedMatch {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false) @OnDelete(action = OnDeleteAction.CASCADE) private AppUser owner;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "lost_report_id", nullable = false) @OnDelete(action = OnDeleteAction.CASCADE) private LostItem lostReport;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "found_report_id", nullable = false) @OnDelete(action = OnDeleteAction.CASCADE) private FoundItem foundReport;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected DismissedMatch() { }

    public DismissedMatch(AppUser owner, LostItem lostReport, FoundItem foundReport) {
        this.id = UUID.randomUUID(); this.owner = owner; this.lostReport = lostReport; this.foundReport = foundReport;
    }

    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }
    public String pairKey() { return lostReport.getId() + ":" + foundReport.getId(); }
}
