package in.fyndo.catalog;

import in.fyndo.api.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;

@Service
public class CatalogService {
    private final CategoryRepository categories;
    private final CityRepository cities;
    private final LocationRepository locations;

    public CatalogService(CategoryRepository categories, CityRepository cities, LocationRepository locations) {
        this.categories = categories;
        this.cities = cities;
        this.locations = locations;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> categories() { return categories.findAllByActiveTrueOrderByNameAsc().stream().map(CategoryResponse::from).toList(); }

    @Transactional(readOnly = true)
    public List<CityResponse> cities() { return cities.findAllByActiveTrueOrderByNameAsc().stream().map(CityResponse::from).toList(); }

    @Transactional(readOnly = true)
    public List<LocationResponse> locations(Long cityId) {
        return (cityId == null ? locations.findAll() : locations.findAllByCityIdAndActiveTrueOrderByNameAsc(cityId))
                .stream().filter(Location::isActive).map(LocationResponse::from).toList();
    }

    @Transactional
    public Category requireCategory(String name) {
        return categories.findByNameIgnoreCaseAndActiveTrue(name.trim())
                .orElseThrow(() -> ApiException.badRequest("Choose a category from the list."));
    }

    @Transactional
    public City requireCity(String name) {
        String cityName = name == null || name.isBlank() ? "Bidar" : name.trim();
        return cities.findByNameIgnoreCaseAndActiveTrue(cityName)
                .orElseThrow(() -> ApiException.badRequest("Choose a supported city."));
    }

    @Transactional
    public Location requireLocation(City city, String name) {
        String normalized = normalize(name);
        return locations.findByCityIdAndNormalizedNameAndActiveTrue(city.getId(), normalized)
                .orElseGet(() -> locations.save(new Location(city, name.trim(), normalized)));
    }

    private String normalize(String value) {
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFKC).toLowerCase().replaceAll("\\s+", " ");
    }
}
