package in.fyndo.report;

import in.fyndo.api.ApiException;
import in.fyndo.api.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@SecurityRequirement(name = "bearerAuth")
public class ReportSearchController {
    private final ReportService reports;
    public ReportSearchController(ReportService reports) { this.reports = reports; }

    @GetMapping
    public PageResponse<ItemResponse> search(@ModelAttribute ReportQuery query) {
        ReportKind kind = switch (query.getKind() == null ? "all" : query.getKind().toLowerCase()) {
            case "", "all" -> null;
            case "lost" -> ReportKind.LOST;
            case "found" -> ReportKind.FOUND;
            default -> throw ApiException.badRequest("Kind must be all, lost, or found.");
        };
        return reports.search(kind, query, true, false);
    }

    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable UUID id) { return reports.get(null, id); }
}
