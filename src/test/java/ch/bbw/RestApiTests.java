package ch.bbw;

import ch.bbw.service.BankService;
import ch.bbw.web.AccountController;
import ch.bbw.web.BankController;
import ch.bbw.web.GlobalExceptionHandler;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests der REST-Schicht (Controller, DTOs, Fehlerbehandlung).
 *
 * Ohne Spring-Kontext: standaloneSetup baut nur die Controller und den
 * Exception-Handler auf. Jeder Test bekommt eine frische Bank (der Konstruktor
 * ist package-private, deshalb liegt diese Klasse im Package ch.bbw).
 */
public class RestApiTests {
    private MockMvc mvc;

    @BeforeEach
    public void setUp() {
        BankService service = new BankService(new Bank(new AccountFactory()));

        mvc = MockMvcBuilders
                .standaloneSetup(new AccountController(service), new BankController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // --- Hilfsmethoden -----------------------------------------------------

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String create(String path) throws Exception {
        String body = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    // --- Konten eröffnen ---------------------------------------------------

    @Test
    @DisplayName("POST /accounts/savings creates a savings account")
    public void testCreateSavings() throws Exception {
        mvc.perform(post("/accounts/savings"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", startsWith("S-")));
    }

    @Test
    @DisplayName("POST /accounts/promo-youth creates a promo youth account")
    public void testCreatePromoYouth() throws Exception {
        mvc.perform(post("/accounts/promo-youth"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", startsWith("Y-")));
    }

    @Test
    @DisplayName("POST /accounts/salary creates a salary account")
    public void testCreateSalary() throws Exception {
        postJson("/accounts/salary", "{\"creditLimit\": -500}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", startsWith("P-")));
    }

    @Test
    @DisplayName("Salary account with positive credit limit is a 400")
    public void testCreateSalaryPositiveLimit() throws Exception {
        postJson("/accounts/salary", "{\"creditLimit\": 500}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    // --- Einzahlen / Abheben ----------------------------------------------

    @Test
    @DisplayName("Deposit and withdraw change the balance")
    public void testDepositAndWithdraw() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 1000}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000));

        postJson("/accounts/" + id + "/withdraw", "{\"amount\": 400}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(600));

        mvc.perform(get("/accounts/" + id + "/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(600));

        mvc.perform(get("/accounts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.balance").value(600));
    }

    @Test
    @DisplayName("Deposit accepts a future ISO-8601 date")
    public void testDepositWithFutureDate() throws Exception {
        String id = create("/accounts/savings");
        String date = Instant.now().plusSeconds(3600).toString();

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 1000, \"date\": \"" + date + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000));
    }

    @Test
    @DisplayName("Promo youth account adds the 1% bonus on deposit")
    public void testPromoYouthBonus() throws Exception {
        String id = create("/accounts/promo-youth");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 1000}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1010));
    }

    @Test
    @DisplayName("Salary account may go into its credit limit, but not beyond")
    public void testSalaryCreditLimit() throws Exception {
        String salary = JsonPath.read(
                postJson("/accounts/salary", "{\"creditLimit\": -500}")
                        .andReturn().getResponse().getContentAsString(), "$.id");

        postJson("/accounts/" + salary + "/withdraw", "{\"amount\": 400}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(-400));

        postJson("/accounts/" + salary + "/withdraw", "{\"amount\": 200}")
                .andExpect(status().isBadRequest());
    }

    // --- Fehlerfälle -------------------------------------------------------

    @Test
    @DisplayName("Withdrawing more than the balance of a savings account is a 400, not a 500")
    public void testWithdrawTooMuch() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 100}").andExpect(status().isOk());

        postJson("/accounts/" + id + "/withdraw", "{\"amount\": 101}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mvc.perform(get("/accounts/" + id + "/balance"))
                .andExpect(jsonPath("$.balance").value(100));
    }

    @Test
    @DisplayName("Unknown account id is a 404 with a JSON error")
    public void testUnknownAccount() throws Exception {
        mvc.perform(get("/accounts/S-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());

        mvc.perform(get("/accounts/S-9999/balance")).andExpect(status().isNotFound());
        postJson("/accounts/S-9999/deposit", "{\"amount\": 100}").andExpect(status().isNotFound());
        postJson("/accounts/S-9999/withdraw", "{\"amount\": 100}").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Zero or negative amount is a 400")
    public void testInvalidAmount() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        postJson("/accounts/" + id + "/deposit", "{\"amount\": -5}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Date in the past is a 400")
    public void testPastDate() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 100, \"date\": \"2000-01-01T00:00:00Z\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @DisplayName("Malformed JSON or date is a 400")
    public void testMalformedBody() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "this is not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 100, \"date\": \"gestern\"}")
                .andExpect(status().isBadRequest());
    }

    // --- Bank --------------------------------------------------------------

    @Test
    @DisplayName("Bank balance and top5 lists")
    public void testBankEndpoints() throws Exception {
        String a = create("/accounts/savings");
        String b = create("/accounts/savings");

        postJson("/accounts/" + a + "/deposit", "{\"amount\": 300}").andExpect(status().isOk());
        postJson("/accounts/" + b + "/deposit", "{\"amount\": 100}").andExpect(status().isOk());

        mvc.perform(get("/bank/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(400));

        mvc.perform(get("/bank/top5/highest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(a))
                .andExpect(jsonPath("$[0].balance").value(300))
                .andExpect(jsonPath("$[1].id").value(b));

        mvc.perform(get("/bank/top5/lowest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(b))
                .andExpect(jsonPath("$[0].balance").value(100));
    }

    @Test
    @DisplayName("GET /accounts/{id}/bookings returns the transaction history")
    public void testBookings() throws Exception {
        String id = create("/accounts/savings");

        postJson("/accounts/" + id + "/deposit", "{\"amount\": 100}").andExpect(status().isOk());
        postJson("/accounts/" + id + "/withdraw", "{\"amount\": 40}").andExpect(status().isOk());

        mvc.perform(get("/accounts/" + id + "/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(100))
                .andExpect(jsonPath("$[0].text").value("Einzahlung"))
                .andExpect(jsonPath("$[1].amount").value(-40))
                .andExpect(jsonPath("$[1].text").value("Auszahlung"));
    }
}