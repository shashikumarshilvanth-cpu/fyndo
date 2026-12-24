package in.fyndo.matching;

import in.fyndo.catalog.Category;
import in.fyndo.catalog.City;
import in.fyndo.catalog.Location;
import in.fyndo.report.FoundItem;
import in.fyndo.report.LostItem;
import in.fyndo.user.AppUser;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedMatchScorerTest {
    private static final MatchWeights WEIGHTS = new MatchWeights(0.15, 0.10, 0.10, 0.10, 0.15, 0.15, 0.10, 0.05, 0.10);
    private final WeightedMatchScorer scorer = new WeightedMatchScorer(WEIGHTS);

    @Test
    void walletReportsNearTheSamePlaceAndTimeScoreAsAPossibleMatch() {
        var lost = lost("Black wallet", "Black wallet with a card holder and worn corner.", "Bidar Bus Stand", "2026-12-22T11:15:00");
        var found = found("Black leather wallet", "Black leather wallet with cards inside, found by the bus stand.", "Near Bidar Bus Stand", "2026-12-22T11:30:00");
        lost.setMatchingDetails("Black", "North Star", "Central bus stop", "Worn corner and stitched card holder", 17.914, 77.519);
        found.setMatchingDetails("Black", "NorthStar", "Bus stand", "Card holder with a worn corner", 17.915, 77.520);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.confidenceScore() >= 70, "Expected a strong match but scored " + score.confidenceScore());
        assertTrue(score.reasons().contains("Item categories align"));
        assertTrue(score.reasons().contains("Reported within a short date range"));
    }

    @Test
    void differentItemsCategoriesPlacesAndDatesScoreAsAnIncorrectMatch() {
        var wallet = lost("Black wallet", "Leather wallet with card holder.", "Bidar Bus Stand", "2026-12-22T11:15:00");
        var umbrella = found("Red umbrella", "Small folded umbrella with a wooden handle.", "Old City Papnash", "2026-11-02T18:20:00");
        umbrella = new FoundItem(umbrella.getReporter(), new Category("Clothing", "clothing"), umbrella.getLocation(), umbrella.getTitle(),
                umbrella.getDescription(), null, umbrella.getImageUrl(), umbrella.getOccurredAt(), umbrella.getItemStatus());

        MatchScore score = scorer.score(wallet, umbrella);

        assertTrue(score.confidenceScore() < 30, "Expected an unrelated pair to score low but got " + score.confidenceScore());
        assertTrue(score.reasons().contains("Some report details are similar"));
    }

    @Test
    void missingOptionalDetailsAreExcludedFromTheNormalizedScore() {
        var lost = lost("Blue backpack", "Blue backpack with a front pocket.", "Railway station", "2026-12-23T12:00:00");
        var found = found("Blue back pack", "A blue bag with a front pocket.", "Near railway station", "2026-12-23T12:00:00");
        lost.setTimeProvided(false);
        found.setTimeProvided(false);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.confidenceScore() >= 70, "Missing optional fields should not count as mismatches");
        assertTrue(!score.factorScores().containsKey("color"));
        assertTrue(!score.factorScores().containsKey("brand"));
        assertTrue(!score.factorScores().containsKey("time"));
    }

    @Test
    void similarNamesAllowSmallSpellingDifferences() {
        var lost = lost("Blue backpack", "Blue canvas bag with a front pocket.", "Railway station", "2026-12-23T12:00:00");
        var found = found("Blue back pack", "Blue canvas bag with front pocket.", "Railway station", "2026-12-23T12:05:00");

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("name") >= 70);
        assertTrue(score.confidenceScore() >= 65);
    }

    @Test
    void differentColorsReduceTheColorFactorEvenWhenNamesAlign() {
        var lost = lost("Travel bag", "Canvas travel bag with two straps.", "Bus stand", "2026-12-23T12:00:00");
        var found = found("Travel bag", "Canvas travel bag with two straps.", "Bus stand", "2026-12-23T12:00:00");
        lost.setMatchingDetails("Black", null, null, null, null, null);
        found.setMatchingDetails("Red", null, null, null, null, null);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("color") < 40);
        assertTrue(score.confidenceScore() < 90);
    }

    @Test
    void closeCoordinatesScoreAsNearby() {
        var lost = lost("Silver key ring", "Three keys on a silver ring.", "Bidar Bus Stand", "2026-12-23T12:00:00");
        var found = found("Silver key ring", "Three keys on a silver ring.", "Old City", "2026-12-23T12:00:00");
        lost.setMatchingDetails(null, null, null, null, 17.9140, 77.5190);
        found.setMatchingDetails(null, null, null, null, 17.9150, 77.5200);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("location") >= 95);
    }

    @Test
    void distantCoordinatesScoreAsUnrelatedLocations() {
        var lost = lost("Silver key ring", "Three keys on a silver ring.", "Bidar Bus Stand", "2026-12-23T12:00:00");
        var found = found("Silver key ring", "Three keys on a silver ring.", "Old City", "2026-12-23T12:00:00");
        lost.setMatchingDetails(null, null, null, null, 17.9140, 77.5190);
        found.setMatchingDetails(null, null, null, null, 28.6139, 77.2090);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("location") == 0);
    }

    @Test
    void aSharedLandmarkCanConnectReportsWithDifferentAreaNames() {
        var lost = lost("Brown notebook", "Brown notebook with a green elastic.", "Market Road", "2026-12-23T12:00:00");
        var found = found("Brown notebook", "Brown notebook with a green elastic.", "Near Gandhi Gunj", "2026-12-23T12:00:00");
        lost.setMatchingDetails("Brown", null, "Gandhi Gunj entrance", null, null, null);
        found.setMatchingDetails("Brown", null, "Gandhi Gunj market gate", null, null, null);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("location") >= 60);
    }

    @Test
    void laterReportsLoseDateProximityPoints() {
        var lost = lost("School ID card", "School ID in a blue holder.", "Nanak Jhira Road", "2026-12-01T12:00:00");
        var found = found("School ID card", "School ID in a blue holder.", "Nanak Jhira Road", "2026-12-22T12:00:00");

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("date") == 0);
        assertTrue(!score.reasons().contains("Reported within a short date range"));
    }

    @Test
    void similarPrivateCharacteristicsContributeToTheScore() {
        var lost = lost("Leather wallet", "Black leather wallet with card slots.", "Bus stand", "2026-12-23T12:00:00");
        var found = found("Leather wallet", "Black leather wallet with card slots.", "Bus stand", "2026-12-23T12:00:00");
        lost.setMatchingDetails("Black", null, null, "Small tear on the inside seam", null, null);
        found.setMatchingDetails("Black", null, null, "Small tear along the inside seam", null, null);

        MatchScore score = scorer.score(lost, found);

        assertTrue(score.factorScores().get("characteristics") >= 50);
        assertTrue(score.reasons().contains("Additional item details align"));
    }

    private LostItem lost(String title, String description, String locationName, String dateTime) {
        LostItem report = new LostItem(user("lost"), new Category("Electronics", "electronics"), location(locationName), title, description,
                null, "/uploads/lost.jpg", time(dateTime));
        report.setTimeProvided(true);
        return report;
    }

    private FoundItem found(String title, String description, String locationName, String dateTime) {
        FoundItem report = new FoundItem(user("found"), new Category("Electronics", "electronics"), location(locationName), title, description,
                null, "/uploads/found.jpg", time(dateTime), "Safe with me");
        report.setTimeProvided(true);
        return report;
    }

    private AppUser user(String label) { return new AppUser(label, label + "@example.test", "hash"); }
    private Location location(String name) { return new Location(new City("Bidar", "Karnataka", "India", "bidar"), name, name.toLowerCase()); }
    private java.time.Instant time(String value) { return LocalDateTime.parse(value).atZone(ZoneId.of("Asia/Kolkata")).toInstant(); }
}
