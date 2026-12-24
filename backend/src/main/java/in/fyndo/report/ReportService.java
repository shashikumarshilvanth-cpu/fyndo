package in.fyndo.report;

import in.fyndo.api.ApiException;
import in.fyndo.api.PageResponse;
import in.fyndo.catalog.CatalogService;
import in.fyndo.catalog.City;
import in.fyndo.matching.MatchingService;
import in.fyndo.notification.NotificationService;
import in.fyndo.security.CurrentUser;
import in.fyndo.user.AppUser;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class ReportService {
    private static final ZoneId BIDAR_ZONE = ZoneId.of("Asia/Kolkata");
    private final ItemReportRepository reports;
    private final LostItemRepository lostItems;
    private final FoundItemRepository foundItems;
    private final CatalogService catalog;
    private final CurrentUser currentUser;
    private final ReportMapper mapper;
    private final MatchingService matching;
    private final NotificationService notifications;

    public ReportService(ItemReportRepository reports, LostItemRepository lostItems, FoundItemRepository foundItems,
                         CatalogService catalog, CurrentUser currentUser, ReportMapper mapper,
                         MatchingService matching, NotificationService notifications) {
        this.reports = reports; this.lostItems = lostItems; this.foundItems = foundItems;
        this.catalog = catalog; this.currentUser = currentUser; this.mapper = mapper;
        this.matching = matching; this.notifications = notifications;
    }

    @Transactional
    public ItemResponse create(ReportKind kind, ReportRequest request) {
        AppUser owner = currentUser.require();
        City city = catalog.requireCity(request.city());
        var category = catalog.requireCategory(request.category());
        var location = catalog.requireLocation(city, request.location());
        String image = validateImagePath(request.image(), kind == ReportKind.FOUND);
        validateCoordinates(request.latitude(), request.longitude());
        var happenedAt = toInstant(request.date(), request.time());
        ItemReport report = kind == ReportKind.LOST
                ? new LostItem(owner, category, location, request.title().trim(), request.description().trim(), clean(request.identifying()), image, happenedAt)
                : new FoundItem(owner, category, location, request.title().trim(), request.description().trim(), clean(request.identifying()), image, happenedAt, clean(request.itemStatus()));
        report.setMatchingDetails(request.color(), request.brand(), request.landmark(), request.characteristics(), request.latitude(), request.longitude());
        report.setTimeProvided(request.time() != null);
        report = kind == ReportKind.LOST ? lostItems.save((LostItem) report) : foundItems.save((FoundItem) report);
        notifications.reportCreated(report);
        matching.matchesForNewReport(report).forEach(notifications::matchFound);
        return mapper.toResponse(report);
    }

    @Transactional
    public ItemResponse update(ReportKind kind, UUID id, ReportRequest request) {
        ItemReport report = requireReport(kind, id);
        requireOwnerOrAdmin(report);
        City city = catalog.requireCity(request.city());
        var category = catalog.requireCategory(request.category());
        var location = catalog.requireLocation(city, request.location());
        String image = request.image() == null || request.image().isBlank() ? null : validateImagePath(request.image(), kind == ReportKind.FOUND);
        validateCoordinates(request.latitude(), request.longitude());
        report.update(category, location, request.title().trim(), request.description().trim(), clean(request.identifying()), image,
                toInstant(request.date(), request.time()), kind == ReportKind.FOUND ? clean(request.itemStatus()) : null);
        report.setMatchingDetails(request.color(), request.brand(), request.landmark(), request.characteristics(), request.latitude(), request.longitude());
        report.setTimeProvided(request.time() != null);
        return mapper.toResponse(reports.save(report));
    }

    @Transactional(readOnly = true)
    public ItemResponse get(ReportKind kind, UUID id) {
        ItemReport report = requireReport(kind, id);
        requireOwnerOrAdmin(report);
        if (report.getStatus() == ReportStatus.HIDDEN && !isAdmin()) throw ApiException.notFound("Report not found.");
        return mapper.toResponse(report);
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemResponse> search(ReportKind kind, ReportQuery query, boolean mine, boolean adminView) {
        if (query.getFrom() != null && query.getTo() != null && query.getFrom().isAfter(query.getTo())) {
            throw ApiException.badRequest("The start date must be before the end date.");
        }
        int page = Math.max(0, query.getPage());
        int size = Math.clamp(query.getSize(), 1, 100);
        Sort.Direction direction = query.getDirection() == null ? Sort.Direction.DESC : query.getDirection();
        String sortBy = switch (query.getSort() == null ? "" : query.getSort()) {
            case "date", "occurredAt" -> "occurredAt";
            case "createdAt" -> "createdAt";
            case "title" -> "title";
            default -> throw ApiException.badRequest("Sort by date, createdAt, or title.");
        };
        var pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Specification<ItemReport> specification = Specification.allOf();
        if (kind != null) specification = specification.and(kindIs(kind));
        if (mine) specification = specification.and((root, criteria, cb) -> cb.equal(root.get("reporter").get("id"), currentUser.require().getId()));
        if (!adminView && !mine) {
            specification = specification.and(kindIs(ReportKind.LOST));
            if (query.getStatus() != null) {
                if (query.getStatus() == ReportStatus.HIDDEN) throw ApiException.badRequest("Hidden reports are not public.");
                specification = specification.and((root, criteria, cb) -> cb.equal(root.get("status"), query.getStatus()));
            } else if (!query.isIncludeRecovered()) {
                specification = specification.and((root, criteria, cb) -> cb.equal(root.get("status"), ReportStatus.OPEN));
            } else {
                specification = specification.and((root, criteria, cb) -> root.get("status").in(ReportStatus.OPEN, ReportStatus.RECOVERED));
            }
        } else if (adminView && !query.isIncludeHidden()) {
            specification = specification.and((root, criteria, cb) -> cb.notEqual(root.get("status"), ReportStatus.HIDDEN));
        }
        if (query.getQ() != null && !query.getQ().isBlank()) {
            String search = "%" + query.getQ().trim().toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, criteria, cb) -> {
                var category = root.join("category", JoinType.LEFT);
                var location = root.join("location", JoinType.LEFT);
                var city = location.join("city", JoinType.LEFT);
                var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
                predicates.add(cb.like(cb.lower(root.get("title")), search));
                predicates.add(cb.like(cb.lower(root.get("description")), search));
                predicates.add(cb.like(cb.lower(root.get("color")), search));
                predicates.add(cb.like(cb.lower(root.get("brand")), search));
                predicates.add(cb.like(cb.lower(root.get("landmark")), search));
                predicates.add(cb.like(cb.lower(root.get("distinctiveCharacteristics")), search));
                predicates.add(cb.like(cb.lower(category.get("name")), search));
                predicates.add(cb.like(cb.lower(location.get("name")), search));
                predicates.add(cb.like(cb.lower(city.get("name")), search));
                if (mine || adminView) predicates.add(cb.like(cb.lower(root.get("identifyingDetails")), search));
                return cb.or(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
            });
        }
        if (query.getCategory() != null && !query.getCategory().isBlank()) specification = specification.and((root, criteria, cb) -> cb.equal(cb.lower(root.join("category").get("name")), query.getCategory().trim().toLowerCase(Locale.ROOT)));
        if (query.getCity() != null && !query.getCity().isBlank()) specification = specification.and((root, criteria, cb) -> cb.equal(cb.lower(root.join("location").join("city").get("name")), query.getCity().trim().toLowerCase(Locale.ROOT)));
        if (query.getLocation() != null && !query.getLocation().isBlank()) specification = specification.and((root, criteria, cb) -> cb.equal(cb.lower(root.join("location").get("name")), query.getLocation().trim().toLowerCase(Locale.ROOT)));
        if (query.getFrom() != null) {
            var start = query.getFrom().atStartOfDay(BIDAR_ZONE).toInstant();
            specification = specification.and((root, criteria, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), start));
        }
        if (query.getTo() != null) {
            var end = query.getTo().plusDays(1).atStartOfDay(BIDAR_ZONE).toInstant();
            specification = specification.and((root, criteria, cb) -> cb.lessThan(root.get("occurredAt"), end));
        }
        Page<ItemResponse> result = reports.findAll(specification, pageable).map(mapper::toResponse);
        return PageResponse.from(result);
    }

    @Transactional
    public ItemResponse updateStatus(ReportKind kind, UUID id, ReportStatus status) {
        if (status == ReportStatus.HIDDEN) throw ApiException.badRequest("Only an administrator can hide a report.");
        ItemReport report = requireReport(kind, id);
        requireOwnerOrAdmin(report);
        ReportStatus previous = report.getStatus();
        report.setStatus(status);
        ItemReport saved = reports.save(report);
        ItemResponse response = mapper.toResponse(saved);
        if (previous != status) notifications.statusChanged(saved, response);
        return response;
    }

    @Transactional
    public void delete(ReportKind kind, UUID id) {
        ItemReport report = requireReport(kind, id);
        requireOwnerOrAdmin(report);
        reports.delete(report);
    }

    @Transactional
    public ItemResponse moderate(UUID id, ReportStatus status) {
        ItemReport report = reports.findById(id).orElseThrow(() -> ApiException.notFound("Report not found."));
        ReportStatus previous = report.getStatus();
        report.setStatus(status);
        ItemReport saved = reports.save(report);
        ItemResponse response = mapper.toResponse(saved);
        if (previous != status) notifications.statusChanged(saved, response);
        return response;
    }

    @Transactional(readOnly = true)
    public ItemReport requireReport(ReportKind kind, UUID id) {
        ItemReport report = reports.findById(id).orElseThrow(() -> ApiException.notFound("Report not found."));
        if (kind != null && !matches(report, kind)) throw ApiException.notFound("Report not found.");
        return report;
    }

    private Specification<ItemReport> kindIs(ReportKind kind) {
        Class<? extends ItemReport> subtype = kind == ReportKind.LOST ? LostItem.class : FoundItem.class;
        return (root, criteria, cb) -> cb.equal(root.type(), subtype);
    }

    private boolean matches(ItemReport report, ReportKind kind) { return kind == ReportKind.FOUND ? report instanceof FoundItem : report instanceof LostItem; }
    private boolean isAdmin() {
        try { return currentUser.require().getRole().name().equals("ADMIN"); }
        catch (ApiException ignored) { return false; }
    }

    private void requireOwnerOrAdmin(ItemReport report) {
        AppUser user = currentUser.require();
        if (!user.getId().equals(report.getReporter().getId()) && !user.getRole().name().equals("ADMIN")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only change your own reports.");
        }
    }

    private Instant toInstant(LocalDate date, LocalTime time) {
        return date.atTime(time == null ? LocalTime.NOON : time).atZone(BIDAR_ZONE).toInstant();
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private String validateImagePath(String image, boolean required) {
        if (image == null || image.isBlank()) {
            if (required) throw ApiException.badRequest("Upload an item photo before creating the found report.");
            return null;
        }
        if (!image.matches("^/(?:uploads|api/v1/media)/[a-zA-Z0-9._-]{1,180}$")) throw ApiException.badRequest("Upload an item photo before creating the report.");
        return image;
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if ((latitude == null) != (longitude == null)) throw ApiException.badRequest("Provide both location coordinates or leave both empty.");
        if (latitude != null && (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)) {
            throw ApiException.badRequest("Location coordinates are outside the valid range.");
        }
    }
}
