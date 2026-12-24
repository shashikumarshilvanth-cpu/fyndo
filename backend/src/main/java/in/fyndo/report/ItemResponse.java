package in.fyndo.report;

public record ItemResponse(
        String id,
        String kind,
        String title,
        String category,
        String location,
        String city,
        String date,
        String time,
        String description,
        String image,
        String status,
        String reporter,
        String itemStatus,
        String color,
        String brand,
        String landmark,
        String characteristics
) { }
