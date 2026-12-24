package in.fyndo.claim;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface OwnershipClaimRepository extends JpaRepository<OwnershipClaim, UUID> {
    boolean existsByMatchId(UUID matchId);

    @EntityGraph(attributePaths = {"match", "match.lostReport", "match.lostReport.category", "match.foundReport", "match.foundReport.category", "match.foundReport.location", "match.foundReport.location.city", "submittedBy", "match.foundReport.reporter"})
    Page<OwnershipClaim> findAllBySubmittedByIdOrderByCreatedAtDesc(UUID ownerId, Pageable pageable);

    @EntityGraph(attributePaths = {"match", "match.lostReport", "match.lostReport.category", "match.lostReport.reporter", "match.foundReport", "match.foundReport.category", "match.foundReport.location", "match.foundReport.location.city", "match.foundReport.reporter", "submittedBy"})
    Page<OwnershipClaim> findAllByMatchFoundReportReporterIdOrderByCreatedAtDesc(UUID finderId, Pageable pageable);

    @EntityGraph(attributePaths = {"match", "match.lostReport", "match.lostReport.category", "match.foundReport", "match.foundReport.category", "match.foundReport.location", "match.foundReport.location.city", "match.foundReport.reporter", "submittedBy"})
    Optional<OwnershipClaim> findById(UUID id);

    boolean existsByMatchFoundReportIdAndSubmittedByIdAndStatusIn(UUID foundReportId, UUID ownerId, Collection<ClaimStatus> statuses);
}
