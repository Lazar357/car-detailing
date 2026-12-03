package rs.ac.signidunum.car_detailing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthAndAuthorizationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    private String registerUserAndGetToken(String email) throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Test Korisnik",
                "email", email,
                "phone", "0619988776",
                "password", "lozinka123",
                "role", "ADMIN" // attempting to pass ADMIN must be ignored
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("USER")))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String loginAndGetToken(String email, String password, String expectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is(expectedRole)))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String adminToken() throws Exception {
        return loginAndGetToken(adminEmail, adminPassword, "ADMIN");
    }

    private LocalDate nextWorkingDay() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private LocalDate nextWeekendDay() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private Map<String, Object> bookingBody(String email, String customerName, String customerPhone) {
        return Map.of(
                "service", "STANDARD",
                "date", nextWorkingDay().toString(),
                "time", "11:00",
                "vehicle", "Audi A4",
                "customer", Map.of(
                        "name", customerName,
                        "phone", customerPhone,
                        "email", email
                )
        );
    }

    @Test
    void userCanRegisterAndLoginAndAdminCannotSelfRegister() throws Exception {
        String userEmail = "user-" + UUID.randomUUID() + "@test.rs";
        registerUserAndGetToken(userEmail);

        loginAndGetToken(userEmail, "lozinka123", "USER");
        loginAndGetToken(adminEmail, adminPassword, "ADMIN");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", userEmail,
                                "password", "pogresna"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        String email = "dup-" + UUID.randomUUID() + "@test.rs";
        registerUserAndGetToken(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Drugi Korisnik",
                                "email", email,
                                "phone", "0611122334",
                                "password", "lozinka123"))))
                .andExpect(status().isConflict());
    }

    @Test
    void roleAccessControlWorksForUserAndAdmin() throws Exception {
        String userEmail = "user-" + UUID.randomUUID() + "@test.rs";
        String userToken = registerUserAndGetToken(userEmail);
        String adminToken = adminToken();

        mockMvc.perform(get("/api/booking")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/booking")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        String bookingDate = nextWorkingDay().toString();
        mockMvc.perform(get("/api/booking/check")
                        .param("date", bookingDate)
                        .param("time", "11:00")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        // A regular user must not be able to book in someone else's name.
        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingBody("someone-else@test.rs", "Podmetnuto Ime", "0600000000"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicle", is("Audi A4")))
                .andExpect(jsonPath("$.customer.name", is("Test Korisnik")))
                .andExpect(jsonPath("$.customer.email", is(userEmail)));

        mockMvc.perform(get("/api/booking")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void sameSlotCannotBeBookedTwice() throws Exception {
        String userEmail = "slot-" + UUID.randomUUID() + "@test.rs";
        String userToken = registerUserAndGetToken(userEmail);
        String body = objectMapper.writeValueAsString(bookingBody(userEmail, "Test Korisnik", "0619988776"));

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void weekendBookingIsRejected() throws Exception {
        String userEmail = "weekend-" + UUID.randomUUID() + "@test.rs";
        String userToken = registerUserAndGetToken(userEmail);

        Map<String, Object> body = Map.of(
                "service", "BASIC",
                "date", nextWeekendDay().toString(),
                "time", "11:00",
                "vehicle", "Audi A4",
                "customer", Map.of(
                        "name", "Test Korisnik",
                        "phone", "0619988776",
                        "email", userEmail
                )
        );

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletedCustomerWithSameEmailIsReactivated() throws Exception {
        String adminToken = adminToken();
        String email = "reactivate-" + UUID.randomUUID() + "@test.rs";

        MvcResult created = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Stari Korisnik",
                                "phone", "0611122334",
                                "email", email))))
                .andExpect(status().isCreated())
                .andReturn();
        int customerId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(delete("/api/customers/" + customerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Novi Korisnik",
                                "phone", "0611122334",
                                "email", email))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(customerId)))
                .andExpect(jsonPath("$.name", is("Novi Korisnik")));
    }

    @Test
    void customerWithActiveBookingCannotBeDeleted() throws Exception {
        String adminToken = adminToken();
        String email = "has-booking-" + UUID.randomUUID() + "@test.rs";

        MvcResult created = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Korisnik Sa Rezervacijom",
                                "phone", "0611122334",
                                "email", email))))
                .andExpect(status().isCreated())
                .andReturn();
        int customerId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingBody(email, "Korisnik Sa Rezervacijom", "0611122334"))))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/customers/" + customerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
    }

    @Test
    void customerIdCannotBeInjectedThroughRequestBody() throws Exception {
        String adminToken = adminToken();
        String firstEmail = "mass-a-" + UUID.randomUUID() + "@test.rs";
        String secondEmail = "mass-b-" + UUID.randomUUID() + "@test.rs";

        MvcResult first = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Prvi Korisnik",
                                "phone", "0611122334",
                                "email", firstEmail))))
                .andExpect(status().isCreated())
                .andReturn();
        int firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asInt();

        MvcResult second = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id", firstId,
                                "name", "Drugi Korisnik",
                                "phone", "0611122335",
                                "email", secondEmail))))
                .andExpect(status().isCreated())
                .andReturn();

        int secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asInt();
        if (secondId == firstId) {
            throw new AssertionError("Client-supplied id must be ignored");
        }

        mockMvc.perform(get("/api/customers/" + firstId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Prvi Korisnik")))
                .andExpect(jsonPath("$.email", is(firstEmail)));
    }

    @Test
    void malformedDateParameterReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/booking/check")
                        .param("date", "not-a-date")
                        .param("time", "11:00")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void staticPagesAreServed() throws Exception {
        mockMvc.perform(get("/login.html")).andExpect(status().isOk());
        mockMvc.perform(get("/register.html")).andExpect(status().isOk());
        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/services/basic.html")).andExpect(status().isOk());
        mockMvc.perform(get("/services/standard.html")).andExpect(status().isOk());
        mockMvc.perform(get("/services/premium.html")).andExpect(status().isOk());
        mockMvc.perform(get("/new/reservation.html")).andExpect(status().isOk());
    }
}
