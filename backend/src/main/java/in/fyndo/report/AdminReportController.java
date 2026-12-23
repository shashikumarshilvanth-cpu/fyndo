package in.fyndo.report;

import in.fyndo.api.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class AdminReportController {
    private final ReportService reports;
    public AdminReportController(ReportService reports) { this.reports = reports; }

    @GetMapping
    public PageResponse<ItemResponse> list(@ModelAttribute ReportQuery query) { return reports.search(null, query, false, true); }

    @PatchMapping("/{id}/status")
    public ItemResponse moderate(@PathVariable UUID id, @Valid @RequestBody ReportStatusRequest request) {
        return reports.moderate(id, request.status());
    }
}
