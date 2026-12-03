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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingLifecycleTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    private String registerUser(String email) throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Test Korisnik",
                "email", email,
                "phone", "0619988776",
                "password", "lozinka123"
        );
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String adminToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", adminEmail,
                                "password", adminPassword))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private LocalDate nextWorkingDay() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private Map<String, Object> bookingBody(String time, String email) {
        return Map.of(
                "service", "STANDARD",
                "date", nextWorkingDay().toString(),
                "time", time,
                "vehicle", "Audi A4",
                "customer", Map.of(
                        "name", "Test Korisnik",
                        "phone", "0619988776",
                        "email", email
                )
        );
    }

    private int createBooking(String token, String time, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingBody(time, email))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asInt();
    }

    @Test
    void userSeesOwnBookingsAndCancellationReleasesSlot() throws Exception {
        String email = "mine-" + UUID.randomUUID() + "@test.rs";
        String token = registerUser(email);
        String date = nextWorkingDay().toString();

        int id = createBooking(token, "09:00", email);

        mockMvc.perform(get("/api/booking/mine")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(id)))
                .andExpect(jsonPath("$[0].status", is("CONFIRMED")));

        mockMvc.perform(post("/api/booking/" + id + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(get("/api/booking/check")
                        .param("date", date)
                        .param("time", "09:00")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(true)));

        // The same slot can be booked again after cancellation.
        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingBody("09:00", email))))
                .andExpect(status().isCreated());
    }

    @Test
    void userCannotCancelAnotherUsersBookingButAdminCan() throws Exception {
        String emailOne = "owner-" + UUID.randomUUID() + "@test.rs";
        String emailTwo = "intruder-" + UUID.randomUUID() + "@test.rs";
        String ownerToken = registerUser(emailOne);
        String otherToken = registerUser(emailTwo);

        int id = createBooking(ownerToken, "10:00", emailOne);

        mockMvc.perform(get("/api/booking/mine")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(post("/api/booking/" + id + "/cancel")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/booking/" + id + "/cancel")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
    }

    @Test
    void adminCanCompleteAndCancelAndCancelledSlotBecomesAvailable() throws Exception {
        String email = "admin-status-" + UUID.randomUUID() + "@test.rs";
        String token = registerUser(email);
        String date = nextWorkingDay().toString();
        int id = createBooking(token, "14:00", email);
        String admin = adminToken();

        mockMvc.perform(patch("/api/booking/" + id + "/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COMPLETED")));

        mockMvc.perform(patch("/api/booking/" + id + "/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(get("/api/booking/check")
                        .param("date", date)
                        .param("time", "14:00")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(true)));

        // Regular users may not change statuses.
        mockMvc.perform(patch("/api/booking/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanBookWithoutSendingCustomerPayload() throws Exception {
        String email = "no-customer-" + UUID.randomUUID() + "@test.rs";
        String token = registerUser(email);

        Map<String, Object> body = Map.of(
                "service", "BASIC",
                "date", nextWorkingDay().toString(),
                "time", "13:00",
                "vehicle", "Golf 7"
        );

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.name", is("Test Korisnik")))
                .andExpect(jsonPath("$.customer.email", is(email)));
    }

    @Test
    void cancelledBookingDoesNotBlockSlot() throws Exception {
        String email = "release-" + UUID.randomUUID() + "@test.rs";
        String token = registerUser(email);
        int id = createBooking(token, "11:30", email);

        mockMvc.perform(post("/api/booking/" + id + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/booking")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingBody("11:30", email))))
                .andExpect(status().isCreated());
    }
}
