package in.fyndo.matching;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ItemMatchRepository extends JpaRepository<ItemMatch, UUID> {
    Optional<ItemMatch> findByLostReportIdAndFoundReportId(UUID lostReportId, UUID foundReportId);

    boolean existsByLostReportIdAndFoundReportId(UUID lostReportId, UUID foundReportId);
    long countByLostReportIdAndFoundReportId(UUID lostReportId, UUID foundReportId);

    @EntityGraph(attributePaths = {"lostReport", "lostReport.category", "lostReport.location", "lostReport.location.city", "lostReport.reporter", "foundReport", "foundReport.category", "foundReport.location", "foundReport.location.city", "foundReport.reporter"})
    Page<ItemMatch> findAllByLostReportReporterIdAndStatusIn(UUID ownerId, java.util.Collection<MatchStatus> statuses, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"lostReport", "lostReport.category", "lostReport.location", "lostReport.location.city", "lostReport.reporter", "foundReport", "foundReport.category", "foundReport.location", "foundReport.location.city", "foundReport.reporter"})
    Optional<ItemMatch> findById(UUID id);
}
