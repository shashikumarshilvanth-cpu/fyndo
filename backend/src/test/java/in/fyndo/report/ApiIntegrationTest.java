package in.fyndo.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.fyndo.catalog.Category;
import in.fyndo.catalog.CategoryRepository;
import in.fyndo.catalog.City;
import in.fyndo.catalog.CityRepository;
import in.fyndo.catalog.Location;
import in.fyndo.catalog.LocationRepository;
import in.fyndo.matching.ItemMatchRepository;
import in.fyndo.matching.MatchingService;
import in.fyndo.user.AppUser;
import in.fyndo.user.UserRepository;
import in.fyndo.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    private static final String PASSWORD = "secure-test-password-123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired ItemReportRepository reports;
    @Autowired CategoryRepository categories;
    @Autowired CityRepository cities;
    @Autowired LocationRepository locations;
    @Autowired ItemMatchRepository matches;
    @Autowired MatchingService matching;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void seedCatalog() {
        if (cities.count() == 0) {
            City city = cities.save(new City("Bidar", "Karnataka", "India", "bidar"));
            categories.save(new Category("Electronics", "electronics"));
            categories.save(new Category("Accessories", "accessories"));
            locations.save(new Location(city, "Gandhi Gunj Market", "gandhi gunj market"));
            locations.save(new Location(city, "Nanak Jhira Road", "nanak jhira road"));
        }
    }

    @Test
    void userCanRegisterLoginCreateSearchUpdateAndDeleteLostAndFoundReports() throws Exception {
        mvc.perform(get("/api/v1/catalog/categories"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/v1/catalog/cities"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Bidar"));
        mvc.perform(get("/api/v1/catalog/locations"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").isNotEmpty());
        String token = register("Aarav Test", "aarav-" + UUID.randomUUID() + "@example.test");
        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"));
        mvc.perform(patch("/api/v1/users/me").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Aarav Updated\",\"email\":\"aarav-updated-" + UUID.randomUUID() + "@example.test\",\"phone\":\"+919999999999\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Aarav Updated"));

        mvc.perform(post("/api/v1/lost-items").contentType(MediaType.APPLICATION_JSON).content(reportJson("/uploads/test.jpg")))
                .andExpect(status().isUnauthorized());

        String imagePath = upload(token);
        String lostId = mvc.perform(post("/api/v1/lost-items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(reportJson(imagePath)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.kind").value("lost"))
                .andExpect(jsonPath("$.category").value("Electronics")).andReturn().getResponse().getContentAsString();
        lostId = mapper.readTree(lostId).get("id").asText();

        mvc.perform(get("/api/v1/lost-items").param("q", "Blue phone").param("page", "0").param("size", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("q", "BLUE PHO").param("city", "bidar").param("location", "gandhi gunj market"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("q", "SMALL STICKER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/lost-items/mine").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/lost-items/" + lostId)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(lostId));
        mvc.perform(put("/api/v1/lost-items/" + lostId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(reportJson(imagePath).replace("Blue phone", "Updated phone")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated phone"));
        mvc.perform(patch("/api/v1/lost-items/" + lostId + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RECOVERED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("recovered"));
        mvc.perform(get("/api/v1/lost-items/mine").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("recovered"));
        mvc.perform(delete("/api/v1/lost-items/" + lostId).header("Authorization", bearer(token))).andExpect(status().isNoContent());

        String foundJson = reportJson(imagePath).replace("Blue phone", "Found earbuds").replace("Electronics", "Accessories");
        String foundResponse = mvc.perform(post("/api/v1/found-items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(foundJson))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.kind").value("found"))
                .andExpect(jsonPath("$.itemStatus").value("Safe with me")).andReturn().getResponse().getContentAsString();
        String foundId = mapper.readTree(foundResponse).get("id").asText();
        mvc.perform(get("/api/v1/found-items/mine").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/found-items/" + foundId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/found-items/" + foundId).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(foundId));
        mvc.perform(put("/api/v1/found-items/" + foundId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(foundJson.replace("Found earbuds", "Updated earbuds")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated earbuds"));
        mvc.perform(get("/api/v1/found-items").header("Authorization", bearer(token)).param("q", "Updated earbuds"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("kind", "found").param("city", "Bidar"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(patch("/api/v1/found-items/" + foundId + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RECOVERED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("recovered"));
        mvc.perform(get("/api/v1/found-items/mine").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("recovered"));
        mvc.perform(delete("/api/v1/found-items/" + foundId).header("Authorization", bearer(token))).andExpect(status().isNoContent());

        String email = "login-" + UUID.randomUUID() + "@example.test";
        register("Login Test", email);
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"incorrect-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reportMutationsAreOwnerScopedAndAdminModerationIsRoleProtected() throws Exception {
        String ownerToken = register("Owner Test", "owner-" + UUID.randomUUID() + "@example.test");
        String otherToken = register("Other Test", "other-" + UUID.randomUUID() + "@example.test");
        String imagePath = upload(ownerToken);
        String response = mvc.perform(post("/api/v1/lost-items").header("Authorization", bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(reportJson(imagePath)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = mapper.readTree(response).get("id").asText();

        mvc.perform(patch("/api/v1/lost-items/" + id + "/status").header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RECOVERED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/lost-items/" + id).header("Authorization", bearer(otherToken))).andExpect(status().isForbidden());

        AppUser admin = users.save(new AppUser("Admin Test", "admin-" + UUID.randomUUID() + "@example.test", passwordEncoder.encode(PASSWORD)));
        admin.setRole(UserRole.ADMIN);
        users.save(admin);
        String adminEmail = admin.getEmail();
        String adminToken = mapper.readTree(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + adminEmail + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("accessToken").asText();

        mvc.perform(get("/api/v1/admin/reports").header("Authorization", bearer(otherToken))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/reports").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/v1/admin/reports/" + id + "/status").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"HIDDEN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("hidden"));
        mvc.perform(get("/api/v1/lost-items/mine").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("hidden"));
        mvc.perform(get("/api/v1/lost-items/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void lostReportCanBeCreatedWithoutAnOptionalPhoto() throws Exception {
        String owner = register("No Photo Owner", "no-photo-" + UUID.randomUUID() + "@example.test");
        String request = "{\"title\":\"Blue backpack\",\"category\":\"Electronics\",\"description\":\"Blue canvas backpack with a front pocket and silver zip.\",\"location\":\"Gandhi Gunj Market\",\"city\":\"Bidar\",\"date\":\"2026-12-23\"}";

        mvc.perform(post("/api/v1/lost-items").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.image").value(""))
                .andExpect(jsonPath("$.kind").value("lost"));
    }

    @Test
    void requestValidationRejectsInvalidRegistrationAndReports() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"A\",\"email\":\"not-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors").isMap());
        String token = register("Validation Test", "validation-" + UUID.randomUUID() + "@example.test");
        mvc.perform(post("/api/v1/found-items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void foundReportsStayPrivateAndMatchingNeverReturnsFoundDetails() throws Exception {
        String lostOwner = register("Wallet Owner", "wallet-owner-" + UUID.randomUUID() + "@example.test");
        String foundReporter = register("Wallet Finder", "wallet-finder-" + UUID.randomUUID() + "@example.test");
        String outsider = register("Other Neighbour", "other-neighbour-" + UUID.randomUUID() + "@example.test");
        String lostImage = upload(lostOwner);
        String foundImage = upload(foundReporter);

        String lostJson = "{\"title\":\"Black wallet\",\"category\":\"Electronics\",\"description\":\"Black leather wallet with a card holder and worn corner.\",\"location\":\"Bidar Bus Stand\",\"city\":\"Bidar\",\"date\":\"2026-12-23\",\"time\":\"11:15\",\"color\":\"Black\",\"brand\":\"North Star\",\"landmark\":\"Bus stand entrance\",\"characteristics\":\"Worn corner and stitched card holder\",\"identifying\":\"A folded old ticket in the inside pocket.\",\"latitude\":17.914,\"longitude\":77.519,\"image\":\"" + lostImage + "\"}";
        String lostResponse = mvc.perform(post("/api/v1/lost-items").header("Authorization", bearer(lostOwner))
                        .contentType(MediaType.APPLICATION_JSON).content(lostJson))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String lostId = mapper.readTree(lostResponse).get("id").asText();
        mvc.perform(get("/api/v1/reports").param("q", "north star"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("q", "bus stand entrance"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("q", "folded old ticket"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/v1/lost-items/mine").header("Authorization", bearer(lostOwner)).param("q", "folded old ticket"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));

        String foundJson = "{\"title\":\"Black leather wallet\",\"category\":\"Electronics\",\"description\":\"Black leather wallet with cards inside, found beside the bus stand entrance.\",\"location\":\"Near Bidar Bus Stand\",\"city\":\"Bidar\",\"date\":\"2026-12-23\",\"time\":\"11:30\",\"color\":\"Black\",\"brand\":\"NorthStar\",\"landmark\":\"Bus stand\",\"characteristics\":\"Stitched card holder and worn corner\",\"latitude\":17.915,\"longitude\":77.520,\"image\":\"" + foundImage + "\",\"itemStatus\":\"Safe with me\"}";
        String foundResponse = mvc.perform(post("/api/v1/found-items").header("Authorization", bearer(foundReporter))
                        .contentType(MediaType.APPLICATION_JSON).content(foundJson))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String foundId = mapper.readTree(foundResponse).get("id").asText();
        String foundMedia = mapper.readTree(foundResponse).get("image").asText();
        String fileName = foundMedia.substring(foundMedia.lastIndexOf('/') + 1);

        mvc.perform(get("/api/v1/reports").param("kind", "found"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/v1/found-items")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/found-items/" + foundId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/found-items/" + foundId).header("Authorization", bearer(lostOwner))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/found-items/" + foundId).header("Authorization", bearer(foundReporter)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(foundId));
        mvc.perform(get("/api/v1/reports/" + foundId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/media/" + fileName)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/media/" + fileName).header("Authorization", bearer(lostOwner))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/media/" + fileName).header("Authorization", bearer(foundReporter))).andExpect(status().isOk());

        String matchBody = mvc.perform(get("/api/v1/matches").header("Authorization", bearer(lostOwner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].confidenceScore").value(org.hamcrest.Matchers.greaterThanOrEqualTo(70)))
                .andExpect(jsonPath("$.content[0].lostReport.id").value(lostId))
                .andExpect(jsonPath("$.content[0].category").value("Electronics"))
                .andExpect(jsonPath("$.content[0].approximateLocation").value("Bidar area"))
                .andExpect(jsonPath("$.content[0].foundReport").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String matchId = mapper.readTree(matchBody).get("content").get(0).get("id").asText();
        org.junit.jupiter.api.Assertions.assertFalse(matchBody.contains("\"title\":\"Black leather wallet\""));
        org.junit.jupiter.api.Assertions.assertFalse(matchBody.contains("\"reporter\":\"Wallet Finder\""));
        org.junit.jupiter.api.Assertions.assertFalse(matchBody.contains(foundMedia));
        mvc.perform(get("/api/v1/matches").header("Authorization", bearer(outsider)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        String ownerNotifications = mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(lostOwner)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String outsiderNotifications = mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(outsider)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(ownerNotifications.contains("MATCH_FOUND"));
        org.junit.jupiter.api.Assertions.assertFalse(outsiderNotifications.contains("MATCH_FOUND"));

        matching.recomputeFor(UUID.fromString(foundId));
        org.junit.jupiter.api.Assertions.assertEquals(1, matches.countByLostReportIdAndFoundReportId(UUID.fromString(lostId), UUID.fromString(foundId)));

        String claimBody = "{\"uniqueMark\":\"The inside label has my initials M K in blue thread.\",\"itemContents\":\"A folded bus ticket and a small library card.\",\"additionalInformation\":\"I can verify the stitching in person.\"}";
        String claimResponse = mvc.perform(post("/api/v1/matches/" + matchId + "/claims").header("Authorization", bearer(lostOwner))
                        .contentType(MediaType.APPLICATION_JSON).content(claimBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn().getResponse().getContentAsString();
        String claimId = mapper.readTree(claimResponse).get("id").asText();
        mvc.perform(post("/api/v1/matches/" + matchId + "/claims").header("Authorization", bearer(outsider))
                        .contentType(MediaType.APPLICATION_JSON).content(claimBody))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/claims/incoming").header("Authorization", bearer(foundReporter)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].uniqueMark").value("The inside label has my initials M K in blue thread."));
        mvc.perform(get("/api/v1/claims/incoming").header("Authorization", bearer(outsider)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/claims/" + claimId + "/recovery-details").header("Authorization", bearer(lostOwner)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/media/" + fileName).header("Authorization", bearer(lostOwner))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/claims/" + claimId + "/decision").header("Authorization", bearer(outsider))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/claims/" + claimId + "/decision").header("Authorization", bearer(foundReporter))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\",\"note\":\"Verified with a private detail.\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(get("/api/v1/claims/" + claimId + "/recovery-details").header("Authorization", bearer(lostOwner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.foundItem.id").value(foundId));
        mvc.perform(get("/api/v1/media/" + fileName).header("Authorization", bearer(lostOwner))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/found-items/" + foundId).header("Authorization", bearer(lostOwner))).andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/claims/" + claimId + "/messages").header("Authorization", bearer(lostOwner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Thank you. I can meet at the bus stand information desk.\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/claims/" + claimId + "/messages").header("Authorization", bearer(foundReporter)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].body").value("Thank you. I can meet at the bus stand information desk."));
        mvc.perform(patch("/api/v1/claims/" + claimId + "/complete").header("Authorization", bearer(foundReporter)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));

        String finderNotifications = mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(foundReporter)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertFalse(finderNotifications.contains("MATCH_FOUND"));
        org.junit.jupiter.api.Assertions.assertTrue(finderNotifications.contains("CLAIM_SUBMITTED"));
    }

    @Test
    void rejectedClaimDoesNotRevealFoundDetailsAndNotifiesOnlyTheClaimOwner() throws Exception {
        String owner = register("Instrument Owner", "instrument-owner-" + UUID.randomUUID() + "@example.test");
        String finder = register("Instrument Finder", "instrument-finder-" + UUID.randomUUID() + "@example.test");
        String lostImage = upload(owner);
        String foundImage = upload(finder);
        String lost = "{\"title\":\"Ivory instrument case\",\"category\":\"Electronics\",\"description\":\"Ivory hard case with a brass latch and canvas handle.\",\"location\":\"Old city market\",\"city\":\"Bidar\",\"date\":\"2026-12-23\",\"image\":\"" + lostImage + "\",\"color\":\"Ivory\",\"brand\":\"Swaran\",\"characteristics\":\"Small brass latch scratch\"}";
        String found = "{\"title\":\"Ivory music case\",\"category\":\"Electronics\",\"description\":\"Ivory instrument case, brass latch and fabric handle.\",\"location\":\"Old city market\",\"city\":\"Bidar\",\"date\":\"2026-12-23\",\"image\":\"" + foundImage + "\",\"color\":\"Ivory\",\"brand\":\"Swaran\",\"characteristics\":\"Tiny scratch near brass latch\",\"itemStatus\":\"Safe with me\"}";
        mvc.perform(post("/api/v1/lost-items").header("Authorization", bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(lost)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/found-items").header("Authorization", bearer(finder)).contentType(MediaType.APPLICATION_JSON).content(found)).andExpect(status().isCreated());
        JsonNode matchesForOwner = mapper.readTree(mvc.perform(get("/api/v1/matches").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String matchId = matchesForOwner.get("content").get(0).get("id").asText();
        String claimId = mapper.readTree(mvc.perform(post("/api/v1/matches/" + matchId + "/claims").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uniqueMark\":\"There is a hidden blue thread near the inner hinge.\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(patch("/api/v1/claims/" + claimId + "/decision").header("Authorization", bearer(finder))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"REJECT\",\"note\":\"The identifying detail did not match.\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(get("/api/v1/claims/" + claimId + "/recovery-details").header("Authorization", bearer(owner)))
                .andExpect(status().isForbidden());
        String ownerNotifications = mvc.perform(get("/api/v1/notifications").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(ownerNotifications.contains("CLAIM_REJECTED"));
        mvc.perform(get("/api/v1/found-items").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
    }

    private String register(String name, String email) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode json = mapper.readTree(response);
        return json.get("accessToken").asText();
    }

    private String upload(String token) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "item.jpg", "image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x01});
        String response = mvc.perform(multipart("/api/v1/uploads").file(file).header("Authorization", bearer(token)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("url").asText();
    }

    private String reportJson(String image) {
        return "{\"title\":\"Blue phone\",\"category\":\"Electronics\",\"description\":\"Black phone with a blue case and a small sticker.\",\"location\":\"Gandhi Gunj Market\",\"city\":\"Bidar\",\"date\":\"2026-12-23\",\"time\":\"11:30\",\"image\":\"" + image + "\",\"identifying\":\"Small scratch on the back\",\"itemStatus\":\"Safe with me\"}";
    }

    private String bearer(String token) { return "Bearer " + token; }
}
