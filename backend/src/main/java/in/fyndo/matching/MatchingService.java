package in.fyndo.matching;

import in.fyndo.api.ApiException;
import in.fyndo.report.FoundItem;
import in.fyndo.report.ItemReport;
import in.fyndo.report.ItemReportRepository;
import in.fyndo.report.LostItem;
import in.fyndo.report.ReportMapper;
import in.fyndo.report.ReportStatus;
import in.fyndo.security.CurrentUser;
import in.fyndo.user.AppUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MatchingService {
    private static final ZoneId BIDAR_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter APPROXIMATE_DATE = DateTimeFormatter.ofPattern("MMM d");
    private final ItemReportRepository reports;
    private final ItemMatchRepository matches;
    private final CurrentUser currentUser;
    private final WeightedMatchScorer scorer;
    private final ReportMapper mapper;
    private final int threshold;
    private final int candidateLimit;

    public MatchingService(ItemReportRepository reports, ItemMatchRepository matches, CurrentUser currentUser,
                           WeightedMatchScorer scorer, ReportMapper mapper,
                           @Value("${fyndo.matching.threshold:65}") int threshold,
                           @Value("${fyndo.matching.candidate-limit:500}") int candidateLimit) {
        this.reports = reports; this.matches = matches; this.currentUser = currentUser;
        this.scorer = scorer; this.mapper = mapper; this.threshold = threshold; this.candidateLimit = candidateLimit;
    }

    @Transactional(readOnly = true)
    public MatchPageResponse findForCurrentUser(int requestedPage, int requestedSize) {
        AppUser owner = currentUser.require();
        int page = Math.max(0, requestedPage);
        int size = Math.clamp(requestedSize, 1, 50);
        var result = matches.findAllByLostReportReporterIdAndStatusIn(owner.getId(),
                List.of(MatchStatus.POSSIBLE_MATCH, MatchStatus.CLAIM_SUBMITTED, MatchStatus.UNDER_REVIEW, MatchStatus.APPROVED),
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("confidenceScore"), Sort.Order.desc("createdAt"))));
        return new MatchPageResponse(result.getContent().stream().map(this::toResponse).toList(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public List<MatchCandidate> matchesForNewReport(ItemReport report) {
        boolean isLost = report instanceof LostItem;
        Specification<ItemReport> specification = (root, query, cb) -> {
            Predicate oppositeKind = cb.equal(root.type(), isLost ? FoundItem.class : LostItem.class);
            Predicate city = cb.equal(root.get("location").get("city").get("id"), report.getLocation().getCity().getId());
            Predicate active = cb.equal(root.get("status"), ReportStatus.OPEN);
            Predicate otherOwner = cb.notEqual(root.get("reporter").get("id"), report.getReporter().getId());
            return cb.and(oppositeKind, city, active, otherOwner);
        };
        List<ItemReport> candidates = reports.findAll(specification,
                PageRequest.of(0, candidateLimit, Sort.by(Sort.Direction.DESC, "occurredAt"))).getContent();
        List<MatchCandidate> created = new ArrayList<>();
        for (ItemReport candidate : candidates) {
            LostItem lost = isLost ? (LostItem) report : (LostItem) candidate;
            FoundItem found = isLost ? (FoundItem) candidate : (FoundItem) report;
            MatchScore score = scorer.score(lost, found);
            if (score.confidenceScore() < threshold) continue;

            var existing = matches.findByLostReportIdAndFoundReportId(lost.getId(), found.getId());
            if (existing.isPresent()) {
                ItemMatch current = existing.get();
                if (current.getStatus() == MatchStatus.POSSIBLE_MATCH) {
                    current.refreshScore(score);
                    matches.save(current);
                }
                continue;
            }

            ItemMatch createdMatch = matches.save(new ItemMatch(lost, found, score));
            created.add(new MatchCandidate(createdMatch, lost.getReporter().getId()));
        }
        return created;
    }

    @Transactional
    public List<MatchCandidate> recomputeFor(UUID reportId) {
        ItemReport report = reports.findById(reportId).orElseThrow(() -> ApiException.notFound("Report not found."));
        return matchesForNewReport(report);
    }

    @Transactional
    public void dismiss(UUID matchId) {
        AppUser owner = currentUser.require();
        ItemMatch match = requireMatch(matchId);
        if (!match.getLostReport().getReporter().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only dismiss a suggestion for your lost report.");
        }
        if (match.getStatus() != MatchStatus.POSSIBLE_MATCH) throw ApiException.badRequest("This suggestion can no longer be dismissed.");
        match.setStatus(MatchStatus.REJECTED);
        matches.save(match);
    }

    @Transactional(readOnly = true)
    public ItemMatch requireMatch(UUID matchId) {
        return matches.findById(matchId).orElseThrow(() -> ApiException.notFound("Possible match not found."));
    }

    public MatchResponse toResponse(ItemMatch match) {
        String approximateLocation = match.getFoundReport().getLocation().getCity().getName() + " area";
        String approximateDate = "Around " + match.getFoundReport().getOccurredAt().atZone(BIDAR_ZONE).format(APPROXIMATE_DATE);
        return new MatchResponse(match.getId().toString(), match.getConfidenceScore(), safeReasons(match.getFactorScores()),
                match.getFoundReport().getCategory().getName(), approximateLocation, approximateDate,
                match.getStatus(), mapper.toResponse(match.getLostReport()), match.getCreatedAt());
    }

    private List<String> safeReasons(String encodedScores) {
        java.util.Map<String, Integer> scores = parseScores(encodedScores);
        List<String> reasons = new ArrayList<>();
        if (scores.getOrDefault("category", 0) >= 75) reasons.add("Item categories align");
        if (scores.getOrDefault("name", 0) >= 45) reasons.add("Item names are similar");
        if (scores.getOrDefault("description", 0) >= 35) reasons.add("Descriptions share details");
        if (scores.getOrDefault("location", 0) >= 65) reasons.add("Reported in a similar area");
        if (scores.getOrDefault("date", 0) >= 75) reasons.add("Reported within a short date range");
        if (scores.getOrDefault("time", 0) >= 70) reasons.add("Approximate times are close");
        if (reasons.isEmpty()) reasons.add("Some report details are similar");
        return List.copyOf(reasons);
    }

    private java.util.Map<String, Integer> parseScores(String value) {
        java.util.Map<String, Integer> parsed = new java.util.HashMap<>();
        if (value == null) return parsed;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\\"([a-z]+)\\\":(\\d+)").matcher(value);
        while (matcher.find()) parsed.put(matcher.group(1), Integer.parseInt(matcher.group(2)));
        return parsed;
    }

    public record MatchCandidate(ItemMatch match, UUID lostOwnerId) { }
}
