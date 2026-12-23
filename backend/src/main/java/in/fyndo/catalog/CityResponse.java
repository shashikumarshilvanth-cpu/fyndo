package in.fyndo.catalog;

public record CityResponse(Long id, String name, String state, String country, String slug) {
    public static CityResponse from(City city) { return new CityResponse(city.getId(), city.getName(), city.getState(), city.getCountry(), city.getSlug()); }
}
