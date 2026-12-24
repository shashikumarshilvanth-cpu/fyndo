package in.fyndo.matching;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record MatchScore(int confidenceScore, List<String> reasons, Map<String, Integer> factorScores) {
    public MatchScore {
        reasons = List.copyOf(reasons);
        factorScores = Map.copyOf(factorScores);
    }

    public String factorScoresJson() {
        return new LinkedHashMap<>(factorScores).entrySet().stream()
                .map(entry -> "\"" + entry.getKey() + "\":" + entry.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }
}
