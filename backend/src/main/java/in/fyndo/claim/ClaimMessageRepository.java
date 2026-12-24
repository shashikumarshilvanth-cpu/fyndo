package in.fyndo.claim;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimMessageRepository extends JpaRepository<ClaimMessage, UUID> {
    List<ClaimMessage> findAllByClaimIdOrderByCreatedAtAsc(UUID claimId);
}
