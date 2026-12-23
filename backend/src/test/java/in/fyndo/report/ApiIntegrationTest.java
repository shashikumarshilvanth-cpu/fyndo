package in.fyndo.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.fyndo.catalog.Category;
import in.fyndo.catalog.CategoryRepository;
import in.fyndo.catalog.City;
import in.fyndo.catalog.CityRepository;
import in.fyndo.catalog.Location;
import in.fyndo.catalog.LocationRepository;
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
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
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
        mvc.perform(get("/api/v1/found-items/" + foundId)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(foundId));
        mvc.perform(put("/api/v1/found-items/" + foundId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(foundJson.replace("Found earbuds", "Updated earbuds")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated earbuds"));
        mvc.perform(get("/api/v1/found-items").param("q", "Updated earbuds"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/v1/reports").param("kind", "found").param("city", "Bidar"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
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
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(patch("/api/v1/admin/reports/" + id + "/status").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"HIDDEN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("hidden"));
        mvc.perform(get("/api/v1/lost-items/mine").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("hidden"));
        mvc.perform(get("/api/v1/lost-items/" + id)).andExpect(status().isNotFound());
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
