package in.fyndo.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReportRequest(
        @NotBlank @Size(min = 3, max = 70) String title,
        @NotBlank @Size(max = 80) String category,
        @NotBlank @Size(min = 15, max = 1000) String description,
        @NotBlank @Size(min = 3, max = 140) String location,
        @Size(max = 100) String city,
        @NotNull LocalDate date,
        LocalTime time,
        @Size(max = 500) String image,
        @Size(max = 500) String identifying,
        @Size(max = 80) String itemStatus,
        @Size(max = 80) String color,
        @Size(max = 120) String brand,
        @Size(max = 140) String landmark,
        @Size(max = 1000) String characteristics,
        Double latitude,
        Double longitude
) { }
