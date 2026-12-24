package in.fyndo.matching;

import java.util.List;

public record MatchPageResponse(List<MatchResponse> content, int page, int size, long totalElements, int totalPages) { }
