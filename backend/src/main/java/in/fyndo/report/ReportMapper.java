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
        String imagePath = report.getImageUrl();
        if (imagePath != null && imagePath.startsWith("/uploads/")) imagePath = "/api/v1/media/" + imagePath.substring("/uploads/".length());
        String image = imagePath == null ? "" : imagePath.startsWith("http://") || imagePath.startsWith("https://")
                ? imagePath : baseUrl + imagePath;
        return new ItemResponse(report.getId().toString(), kind, report.getTitle(), report.getCategory().getName(),
                report.getLocation().getName(), report.getLocation().getCity().getName(), localDateTime.toLocalDate().toString(),
                localDateTime.toLocalTime().withSecond(0).withNano(0).toString(), report.getDescription(), image,
                report.getStatus().name().toLowerCase(), report.getReporter().getFullName(), report.getItemStatus(),
                report.getColor(), report.getBrand(), report.getLandmark(), report.getDistinctiveCharacteristics());
    }
}
