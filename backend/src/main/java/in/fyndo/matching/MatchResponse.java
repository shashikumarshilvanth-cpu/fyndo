package in.fyndo.matching;

import in.fyndo.report.ItemResponse;

import java.time.Instant;
import java.util.List;

public record MatchResponse(
        String id,
        int confidenceScore,
        List<String> reasons,
        String category,
        String approximateLocation,
        String approximateDate,
        MatchStatus status,
        ItemResponse lostReport,
        Instant createdAt
) { }
