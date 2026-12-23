package in.fyndo.catalog;

public record LocationResponse(Long id, String name, Long cityId, String city) {
    public static LocationResponse from(Location location) { return new LocationResponse(location.getId(), location.getName(), location.getCity().getId(), location.getCity().getName()); }
}
