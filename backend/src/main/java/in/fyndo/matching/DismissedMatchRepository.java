package in.fyndo.matching;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DismissedMatchRepository extends JpaRepository<DismissedMatch, UUID> {
    List<DismissedMatch> findAllByOwnerId(UUID ownerId);
    boolean existsByOwnerIdAndLostReportIdAndFoundReportId(UUID ownerId, UUID lostReportId, UUID foundReportId);
}
