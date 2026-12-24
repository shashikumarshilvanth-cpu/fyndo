package in.fyndo.claim;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class ClaimController {
    private final ClaimService claims;
    public ClaimController(ClaimService claims) { this.claims = claims; }

    @GetMapping("/api/v1/claims/mine")
    public List<ClaimResponse> mine(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return claims.mine(page, size);
    }

    @GetMapping("/api/v1/claims/incoming")
    public List<ClaimResponse> incoming(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return claims.incoming(page, size);
    }

    @PostMapping("/api/v1/matches/{matchId}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse submit(@PathVariable UUID matchId, @Valid @RequestBody ClaimRequest request) {
        return claims.submit(matchId, request);
    }

    @PatchMapping("/api/v1/claims/{claimId}/decision")
    public ClaimResponse decide(@PathVariable UUID claimId, @Valid @RequestBody ClaimDecisionRequest request) {
        return claims.decide(claimId, request);
    }

    @GetMapping("/api/v1/claims/{claimId}/recovery-details")
    public RecoveryDetailsResponse recoveryDetails(@PathVariable UUID claimId) { return claims.recoveryDetails(claimId); }

    @GetMapping("/api/v1/claims/{claimId}/messages")
    public List<ClaimMessageResponse> messages(@PathVariable UUID claimId) { return claims.listMessages(claimId); }

    @PostMapping("/api/v1/claims/{claimId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimMessageResponse sendMessage(@PathVariable UUID claimId, @Valid @RequestBody ClaimMessageRequest request) {
        return claims.sendMessage(claimId, request);
    }

    @PatchMapping("/api/v1/claims/{claimId}/complete")
    public ClaimResponse complete(@PathVariable UUID claimId) { return claims.complete(claimId); }
}
