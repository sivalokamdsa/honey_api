package in.co.sivalokam.honey.auth;

import in.co.sivalokam.honey.TestcontainersConfiguration;
import in.co.sivalokam.honey.registrations.RegistrationService;
import in.co.sivalokam.honey.registrations.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    MockMvc mvc;

    @Autowired
    RegistrationService registrations;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void checkoutRequiresLoginAndLogoutEndsTheSession() throws Exception {
        String phone = randomPhone();
        register(phone);

        // Anonymous: 401 in the standard ProblemDetail shape
        mvc.perform(post("/api/v1/checkout/orders")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Please log in to continue"));

        // A made-up token authenticates nothing
        mvc.perform(post("/api/v1/checkout/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        // Logged in: the request passes security and fails only on body validation
        String token = login(phone).get("token").asString();
        mvc.perform(post("/api/v1/checkout/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        // Logout ends the session, so the same token stops working
        mvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/checkout/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void newRegistrationsAreUsersAndRoleCanBeChangedOnTheBackend() throws Exception {
        String phone = randomPhone();
        register(phone);

        assertThat(login(phone).get("role").asString()).isEqualTo("USER");

        registrations.changeRole(phone, Role.ADMIN);

        assertThat(login(phone).get("role").asString()).isEqualTo("ADMIN");
    }

    @Test
    void registrationCannotChooseItsOwnRole() throws Exception {
        String phone = randomPhone();
        String body = """
                {"fullName":"Asha Rao","phone":"%s","password":"%s","consent":true,"role":"ADMIN"}
                """.formatted(phone, PASSWORD);

        mvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        assertThat(login(phone).get("role").asString()).isEqualTo("USER");
    }

    @Test
    void changePasswordReplacesThePasswordAndKeepsOtherSessions() throws Exception {
        String phone = randomPhone();
        register(phone);
        String token = login(phone).get("token").asString();
        String otherSession = login(phone).get("token").asString();

        // Anonymous: 401
        mvc.perform(post("/api/v1/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(PASSWORD, "newsecret1")))
                .andExpect(status().isUnauthorized());

        // Wrong current password: 400, not 401, so the frontend does not log the user out
        mvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody("wrong-pass", "newsecret1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Current password is incorrect"))
                .andExpect(jsonPath("$.errors.currentPassword").value("Current password is incorrect"));

        // Success: 2xx, no body needed
        mvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(PASSWORD, "newsecret1")))
                .andExpect(status().isNoContent());

        // Old password no longer works; new one does
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, PASSWORD)))
                .andExpect(status().isUnauthorized());
        assertThat(loginWith(phone, "newsecret1").get("token").asString()).isNotBlank();

        // The session that changed the password still works; the other session stays active
        mvc.perform(post("/api/v1/checkout/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/checkout/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherSession)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changePasswordValidatesTheNewPassword() throws Exception {
        String phone = randomPhone();
        register(phone);
        String token = login(phone).get("token").asString();

        mvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody(PASSWORD, "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());

        mvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"newsecret1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.currentPassword").exists());
    }

    private static String changeBody(String current, String next) {
        return "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next);
    }

    private JsonNode loginWith(String phone, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, password)))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private void register(String phone) throws Exception {
        String body = """
                {"fullName":"Asha Rao","phone":"%s","password":"%s","consent":true}
                """.formatted(phone, PASSWORD);
        mvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    private JsonNode login(String phone) throws Exception {
        String body = """
                {"phone":"%s","password":"%s"}
                """.formatted(phone, PASSWORD);
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private static String randomPhone() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}
