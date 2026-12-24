package in.fyndo.report;

import in.fyndo.api.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lost-items")
@SecurityRequirement(name = "bearerAuth")
public class LostItemController {
    private final ReportService reports;
    public LostItemController(ReportService reports) { this.reports = reports; }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody ReportRequest request) {
        ItemResponse result = reports.create(ReportKind.LOST, request);
        return ResponseEntity.created(URI.create("/api/v1/lost-items/" + result.id())).body(result);
    }

    @GetMapping
    public PageResponse<ItemResponse> list(@ModelAttribute ReportQuery query) { return reports.search(ReportKind.LOST, query, true, false); }

    @GetMapping("/mine")
    @SecurityRequirement(name = "bearerAuth")
    public PageResponse<ItemResponse> mine(@ModelAttribute ReportQuery query) { return reports.search(ReportKind.LOST, query, true, false); }

    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable UUID id) { return reports.get(ReportKind.LOST, id); }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public ItemResponse update(@PathVariable UUID id, @Valid @RequestBody ReportRequest request) { return reports.update(ReportKind.LOST, id, request); }

    @PatchMapping("/{id}/status")
    @SecurityRequirement(name = "bearerAuth")
    public ItemResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody ReportStatusRequest request) { return reports.updateStatus(ReportKind.LOST, id, request.status()); }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> delete(@PathVariable UUID id) { reports.delete(ReportKind.LOST, id); return ResponseEntity.noContent().build(); }
}
