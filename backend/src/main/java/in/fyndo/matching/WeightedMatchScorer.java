package in.fyndo.matching;

import in.fyndo.report.ItemReport;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class WeightedMatchScorer {
    private static final ZoneId BIDAR_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Set<String> STOP_WORDS = Set.of("a", "an", "and", "at", "by", "for", "found", "in", "item", "near", "of", "on", "the", "to", "with");
    private final MatchWeights weights;

    public WeightedMatchScorer(MatchWeights weights) { this.weights = weights; }

    public MatchScore score(ItemReport lost, ItemReport found) {
        Map<String, Double> factors = new LinkedHashMap<>();
        add(factors, "category", weights.category(), compare(lost.getCategory().getName(), found.getCategory().getName()));
        add(factors, "name", weights.title(), compare(lost.getTitle(), found.getTitle()));
        addOptional(factors, "color", weights.color(), lost.getColor(), found.getColor());
        addOptional(factors, "brand", weights.brand(), lost.getBrand(), found.getBrand());
        addOptional(factors, "description", weights.description(), lost.getDescription(), found.getDescription());

        Double locationScore = locationSimilarity(lost, found);
        if (locationScore != null) add(factors, "location", weights.location(), locationScore);
        addOptional(factors, "date", weights.date(), dateSimilarity(lost, found));
        if (lost.isTimeProvided() && found.isTimeProvided()) add(factors, "time", weights.time(), timeSimilarity(lost, found));

        String lostCharacteristics = join(lost.getDistinctiveCharacteristics(), lost.getIdentifyingDetails());
        String foundCharacteristics = join(found.getDistinctiveCharacteristics(), found.getIdentifyingDetails());
        addOptional(factors, "characteristics", weights.characteristics(), lostCharacteristics, foundCharacteristics);

        double totalWeight = factors.keySet().stream().mapToDouble(this::weightFor).sum();
        double weightedScore = factors.entrySet().stream().mapToDouble(entry -> entry.getValue() * weightFor(entry.getKey())).sum() / totalWeight;
        Map<String, Integer> normalized = factors.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, entry -> (int) Math.round(entry.getValue() * 100), (a, b) -> a, LinkedHashMap::new));

        var reasons = new ArrayList<String>();
        if (value(factors, "category") >= .75) reasons.add("Item categories align");
        if (value(factors, "name") >= .45) reasons.add("Item names are similar");
        if (value(factors, "color") >= .7) reasons.add("Colour details align");
        if (value(factors, "brand") >= .7) reasons.add("Brand details align");
        if (value(factors, "description") >= .35) reasons.add("Descriptions share details");
        if (value(factors, "location") >= .65) reasons.add("Reported in a similar area");
        if (value(factors, "date") >= .75) reasons.add("Reported within a short date range");
        if (value(factors, "time") >= .7) reasons.add("Approximate times are close");
        if (value(factors, "characteristics") >= .4) reasons.add("Additional item details align");
        if (reasons.isEmpty()) reasons.add("Some report details are similar");

        return new MatchScore((int) Math.round(Math.clamp(weightedScore, 0, 1) * 100), reasons, normalized);
    }

    private double weightFor(String factor) {
        return switch (factor) {
            case "category" -> weights.category();
            case "name" -> weights.title();
            case "color" -> weights.color();
            case "brand" -> weights.brand();
            case "description" -> weights.description();
            case "location" -> weights.location();
            case "date" -> weights.date();
            case "time" -> weights.time();
            case "characteristics" -> weights.characteristics();
            default -> 0;
        };
    }

    private void add(Map<String, Double> factors, String key, double weight, double score) {
        if (weight > 0) factors.put(key, Math.clamp(score, 0, 1));
    }

    private void addOptional(Map<String, Double> factors, String key, double weight, String first, String second) {
        if (present(first) && present(second)) add(factors, key, weight, compare(first, second));
    }

    private void addOptional(Map<String, Double> factors, String key, double weight, Double score) {
        if (score != null) add(factors, key, weight, score);
    }

    private Double locationSimilarity(ItemReport first, ItemReport second) {
        if (first.getLatitude() != null && first.getLongitude() != null && second.getLatitude() != null && second.getLongitude() != null) {
            double distanceKm = haversine(first.getLatitude(), first.getLongitude(), second.getLatitude(), second.getLongitude());
            return Math.max(0, 1 - distanceKm / 25.0);
        }
        String firstPlace = join(first.getLocation().getName(), first.getLandmark());
        String secondPlace = join(second.getLocation().getName(), second.getLandmark());
        return compare(firstPlace, secondPlace);
    }

    private double dateSimilarity(ItemReport first, ItemReport second) {
        long days = Math.abs(ChronoUnit.DAYS.between(first.getOccurredAt(), second.getOccurredAt()));
        return Math.max(0, 1 - days / 10.0);
    }

    private double timeSimilarity(ItemReport first, ItemReport second) {
        long difference = Math.abs(ChronoUnit.MINUTES.between(first.getOccurredAt().atZone(BIDAR_ZONE).toLocalTime(),
                second.getOccurredAt().atZone(BIDAR_ZONE).toLocalTime()));
        return Math.max(0, 1 - Math.min(difference, 1440 - difference) / 360.0);
    }

    private static double compare(String first, String second) {
        String left = normalize(first);
        String right = normalize(second);
        if (left.isEmpty() || right.isEmpty()) return 0;
        if (left.equals(right)) return 1;
        Set<String> leftTokens = tokens(left);
        Set<String> rightTokens = tokens(right);
        Set<String> union = new java.util.HashSet<>(leftTokens);
        union.addAll(rightTokens);
        Set<String> common = new java.util.HashSet<>(leftTokens);
        common.retainAll(rightTokens);
        double tokenScore = union.isEmpty() ? 0 : (double) common.size() / union.size();
        double substringScore = left.contains(right) || right.contains(left) ? .88 : 0;
        double ngramScore = dice(bigrams(left), bigrams(right));
        double editScore = 1 - (double) levenshtein(left, right) / Math.max(left.length(), right.length());
        return Math.clamp(Math.max(Math.max(tokenScore, substringScore), Math.max(ngramScore, editScore)), 0, 1);
    }

    private static Set<String> tokens(String value) {
        return Arrays.stream(value.split("[^\\p{L}\\p{N}]+"))
                .filter(token -> token.length() > 1 && !STOP_WORDS.contains(token))
                .collect(Collectors.toSet());
    }

    private static Set<String> bigrams(String text) {
        String compact = text.replace(" ", "");
        if (compact.length() < 2) return Set.of(compact);
        java.util.HashSet<String> result = new java.util.HashSet<>();
        for (int i = 0; i < compact.length() - 1; i++) result.add(compact.substring(i, i + 2));
        return result;
    }

    private static double dice(Set<String> left, Set<String> right) {
        if (left.isEmpty() || right.isEmpty()) return 0;
        long common = left.stream().filter(right::contains).count();
        return 2.0 * common / (left.size() + right.size());
    }

    private static int levenshtein(String first, String second) {
        int[] previous = new int[second.length() + 1];
        int[] current = new int[second.length() + 1];
        for (int j = 0; j <= second.length(); j++) previous[j] = j;
        for (int i = 1; i <= first.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= second.length(); j++) {
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + (first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1));
            }
            int[] swap = previous; previous = current; current = swap;
        }
        return previous[second.length()];
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double earthKm = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earthKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static double value(Map<String, Double> factors, String key) { return factors.getOrDefault(key, -1.0); }
    private static boolean present(String value) { return value != null && !value.isBlank(); }
    private static String join(String first, String second) {
        return (present(first) ? first.trim() : "") + " " + (present(second) ? second.trim() : "");
    }
    private static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFKD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
    }
}
