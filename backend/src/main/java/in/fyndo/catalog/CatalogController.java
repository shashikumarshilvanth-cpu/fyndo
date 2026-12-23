package in.fyndo.catalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {
    private final CatalogService catalogService;
    public CatalogController(CatalogService catalogService) { this.catalogService = catalogService; }

    @GetMapping("/categories") public List<CategoryResponse> categories() { return catalogService.categories(); }
    @GetMapping("/cities") public List<CityResponse> cities() { return catalogService.cities(); }
    @GetMapping("/locations") public List<LocationResponse> locations(@RequestParam(required = false) Long cityId) { return catalogService.locations(cityId); }
}
