package in.fyndo.report;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.ZoneId;

@Component
public class ReportMapper {
    private static final ZoneId BIDAR_ZONE = ZoneId.of("Asia/Kolkata");
    private final String baseUrl;

    public ReportMapper(@Value("${fyndo.base-url}") String baseUrl) { this.baseUrl = baseUrl.replaceAll("/$", ""); }

    public ItemResponse toResponse(ItemReport report) {
        String kind = report instanceof FoundItem ? "found" : "lost";
        var localDateTime = report.getOccurredAt().atZone(BIDAR_ZONE);
        String image = report.getImageUrl().startsWith("http://") || report.getImageUrl().startsWith("https://")
                ? report.getImageUrl() : baseUrl + report.getImageUrl();
        return new ItemResponse(report.getId().toString(), kind, report.getTitle(), report.getCategory().getName(),
                report.getLocation().getName(), report.getLocation().getCity().getName(), localDateTime.toLocalDate().toString(),
                localDateTime.toLocalTime().withSecond(0).withNano(0).toString(), report.getDescription(), image,
                report.getStatus().name().toLowerCase(), report.getReporter().getFullName(), report.getItemStatus());
    }
}
