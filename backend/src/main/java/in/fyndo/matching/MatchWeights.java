package in.fyndo.matching;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fyndo.matching.weights")
public record MatchWeights(
        double category,
        double title,
        double color,
        double brand,
        double description,
        double location,
        double date,
        double time,
        double characteristics
) { }
