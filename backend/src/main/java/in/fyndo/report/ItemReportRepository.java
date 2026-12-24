package in.fyndo.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.UUID;
import java.util.List;

public interface ItemReportRepository extends JpaRepository<ItemReport, UUID>, JpaSpecificationExecutor<ItemReport> {
    List<ItemReport> findAllByImageUrl(String imageUrl);
    @Override
    @EntityGraph(attributePaths = {"reporter", "category", "location", "location.city"})
    Page<ItemReport> findAll(Specification<ItemReport> specification, Pageable pageable);
}
