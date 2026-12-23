package in.fyndo.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, Long> {
    Optional<City> findByNameIgnoreCaseAndActiveTrue(String name);
    List<City> findAllByActiveTrueOrderByNameAsc();
}
