package in.fyndo.matching;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matches")
@SecurityRequirement(name = "bearerAuth")
public class MatchController {
    private final MatchingService matching;

    public MatchController(MatchingService matching) { this.matching = matching; }

    @GetMapping
    public MatchPageResponse list(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return matching.findForCurrentUser(page, size);
    }

    @DeleteMapping("/{matchId}")
    public ResponseEntity<Void> dismiss(@PathVariable UUID matchId) {
        matching.dismiss(matchId);
        return ResponseEntity.noContent().build();
    }
}
