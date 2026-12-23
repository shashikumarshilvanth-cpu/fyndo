package in.fyndo.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LocationRepository extends JpaRepository<Location, Long> {
    Optional<Location> findByCityIdAndNormalizedNameAndActiveTrue(Long cityId, String normalizedName);
    List<Location> findAllByCityIdAndActiveTrueOrderByNameAsc(Long cityId);
}
