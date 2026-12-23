package in.fyndo.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.UUID;

public interface ItemReportRepository extends JpaRepository<ItemReport, UUID>, JpaSpecificationExecutor<ItemReport> { }
