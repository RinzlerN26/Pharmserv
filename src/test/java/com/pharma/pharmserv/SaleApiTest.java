package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import com.jayway.jsonpath.JsonPath;
import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Repositories.MedicineBatchRepository;
import com.pharma.pharmserv.Repositories.MedicineRepository;
import com.pharma.pharmserv.Repositories.SaleRepository;
import com.pharma.pharmserv.Repositories.StockMovementRepository;

@SuppressWarnings("null")
class SaleApiTest extends IntegrationTestBase {

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private MedicineBatchRepository batchRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private StockMovementRepository movementRepository;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private Clock clock;

    private User alice;
    private User bob;
    private Medicine medicine;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        alice = saveUser("alice", Role.USER);
        bob = saveUser("bobby", Role.USER);
        medicine = saveMedicine(alice);
        today = LocalDate.now(clock);
    }

    @Test
    void sellsBatchesThatExpireFirst() throws Exception {
        Integer late = saveBatch("LATE", today.plusDays(90), 10);
        Integer early = saveBatch("EARLY", today.plusDays(10), 3);
        Integer sameDay = saveBatch("SAME-DAY", today.plusDays(10), 4);

        sell(alice, "key-1", 8, "12.50")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(100.0))
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].batchNumber").value("EARLY"))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.items[1].batchNumber").value("SAME-DAY"))
                .andExpect(jsonPath("$.items[1].quantity").value(4))
                .andExpect(jsonPath("$.items[2].batchNumber").value("LATE"))
                .andExpect(jsonPath("$.items[2].quantity").value(1));

        assertThat(List.of(stock(early), stock(sameDay), stock(late))).containsExactly(0, 0, 9);
        send(alice, get("/ms/medicines/{id}/stock-history", medicine.getId()))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].batchNumber").value("LATE"))
                .andExpect(jsonPath("$.content[0].type").value("SALE"))
                .andExpect(jsonPath("$.content[0].quantityChange").value(-1))
                .andExpect(jsonPath("$.content[0].quantityAfter").value(9));
    }

    @Test
    void skipsBatchesThatCannotBeSold() throws Exception {
        Integer expired = saveBatch("EXPIRED", today.minusDays(1), 5);
        Integer noExpiry = saveBatch("NO-EXPIRY", null, 5);
        saveBatch("EMPTY", today, 0);
        Integer expiresToday = saveBatch("TODAY", today, 5);

        sell(alice, "key-1", 5, "10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].batchNumber").value("TODAY"));

        assertThat(List.of(stock(expired), stock(noExpiry), stock(expiresToday))).containsExactly(5, 5, 0);
    }

    @Test
    void notEnoughStockChangesNothing() throws Exception {
        Integer first = saveBatch("B1", today.plusDays(10), 3);
        Integer second = saveBatch("B2", today.plusDays(20), 4);

        sell(alice, "key-1", 8, "10")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only 7 available to sell."));

        assertThat(List.of(stock(first), stock(second))).containsExactly(3, 4);
        assertThat(saleRepository.count()).isZero();
        assertThat(movementRepository.count()).isZero();
    }

    @Test
    void previewShowsBatchesWithoutChangingStock() throws Exception {
        Integer late = saveBatch("LATE", today.plusDays(90), 10);
        Integer early = saveBatch("EARLY", today.plusDays(10), 3);

        preview(alice, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].batchNumber").value("EARLY"))
                .andExpect(jsonPath("$[0].quantity").value(3))
                .andExpect(jsonPath("$[1].batchNumber").value("LATE"))
                .andExpect(jsonPath("$[1].quantity").value(2));

        assertThat(List.of(stock(early), stock(late))).containsExactly(3, 10);
        assertThat(saleRepository.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({ "key-1, 0, 10", "key-1, 1, 0", "key-1, 1, 10.555", "' ', 1, 10" })
    void invalidSaleIsRejected(String key, int quantity, String price) throws Exception {
        saveBatch("B1", today.plusDays(10), 5);

        sell(alice, key, quantity, price).andExpect(status().isBadRequest());

        assertThat(saleRepository.count()).isZero();
    }

    @Test
    void saleWithoutKeyIsRejected() throws Exception {
        saveBatch("B1", today.plusDays(10), 5);

        send(alice, post("/ms/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(saleBody(1, "10")))
                .andExpect(status().isBadRequest());

        assertThat(saleRepository.count()).isZero();
    }

    @Test
    void userCannotSellOrSeeAnotherUsersStock() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);
        sell(alice, "key-1", 1, "10").andExpect(status().isCreated());

        sell(bob, "key-2", 1, "10").andExpect(status().isNotFound());
        preview(bob, 1).andExpect(status().isNotFound());

        assertThat(stock(batch)).isEqualTo(4);
        send(alice, get("/ms/sales")).andExpect(jsonPath("$.totalElements").value(1));
        send(bob, get("/ms/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void soldBatchAndMedicineCannotBeDeleted() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);
        sell(alice, "key-1", 1, "10").andExpect(status().isCreated());

        send(alice, delete("/ms/batches/{id}", batch)).andExpect(status().isConflict());
        send(alice, delete("/ms/medicines/{id}", medicine.getId())).andExpect(status().isConflict());

        send(alice, get("/ms/sales"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].items[0].batchNumber").value("B1"));
    }

    @Test
    void sameKeyReturnsTheFirstSale() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);

        Integer firstId = saleId(sell(alice, "key-1", 5, "12.50")
                .andExpect(status().isCreated()).andReturn().getResponse());
        sell(alice, "key-1", 5, "12.5")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.items[0].quantity").value(5));

        assertThat(stock(batch)).isZero();
        assertThat(saleRepository.count()).isEqualTo(1);
        assertThat(movementRepository.count()).isEqualTo(1);
    }

    @Test
    void sameKeyCannotBeUsedForADifferentSale() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);
        sell(alice, "key-1", 1, "10").andExpect(status().isCreated());

        sell(alice, "key-1", 2, "10").andExpect(status().isUnprocessableEntity());

        assertThat(stock(batch)).isEqualTo(4);
        assertThat(saleRepository.count()).isEqualTo(1);
    }

    @Test
    void twoUsersCanUseTheSameKey() throws Exception {
        saveBatch("B1", today.plusDays(10), 5);
        sell(alice, "key-1", 1, "10").andExpect(status().isCreated());

        medicine = saveMedicine(bob);
        saveBatch("B1", today.plusDays(10), 5);
        sell(bob, "key-1", 1, "10").andExpect(status().isCreated());

        assertThat(saleRepository.count()).isEqualTo(2);
    }

    @Test
    void keyOfAFailedSaleCanBeUsedAgain() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 1);
        sell(alice, "key-1", 3, "10").andExpect(status().isConflict());

        changeStock(batch, "PURCHASE", 5).andExpect(status().isOk());
        sell(alice, "key-1", 3, "10").andExpect(status().isCreated());

        assertThat(stock(batch)).isEqualTo(3);
    }

    @Test
    void twoSalesAtOnceCannotSellTheSameStock() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);

        List<MockHttpServletResponse> responses = runTogether(
                this::lockMedicine,
                () -> sell(alice, "key-1", 5, "10").andReturn().getResponse(),
                () -> sell(alice, "key-2", 5, "10").andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsExactlyInAnyOrder(201, 409);
        assertThat(stock(batch)).isZero();
        assertThat(saleRepository.count()).isEqualTo(1);
    }

    @Test
    void sameKeyTwiceAtOnceSellsOnce() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 5);

        List<MockHttpServletResponse> responses = runTogether(
                this::lockMedicine,
                () -> sell(alice, "key-1", 2, "10").andReturn().getResponse(),
                () -> sell(alice, "key-1", 2, "10").andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactly(201, 201);
        assertThat(saleId(responses.get(0))).isEqualTo(saleId(responses.get(1)));
        assertThat(stock(batch)).isEqualTo(3);
    }

    @Test
    void saleAndAdjustmentAtOnceBothCount() throws Exception {
        Integer batch = saveBatch("B1", today.plusDays(10), 10);

        List<MockHttpServletResponse> responses = runTogether(
                () -> batchRepository.findByIdForUpdate(batch).orElseThrow(),
                () -> sell(alice, "key-1", 3, "10").andReturn().getResponse(),
                () -> changeStock(batch, "ADJUSTMENT", -2).andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactly(201, 200);
        assertThat(stock(batch)).isEqualTo(5);
    }

    private List<MockHttpServletResponse> runTogether(
            Runnable takeLock,
            Callable<MockHttpServletResponse> first,
            Callable<MockHttpServletResponse> second) throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            List<Future<MockHttpServletResponse>> requests = transaction.execute(status -> {
                takeLock.run();
                List<Future<MockHttpServletResponse>> started = List.of(
                        threads.submit(first), threads.submit(second));
                await().atMost(Duration.ofSeconds(20))
                        .pollInterval(Duration.ofMillis(200))
                        .until(() -> waitingTransactions() == 2);
                return started;
            });
            return List.of(
                    requests.get(0).get(20, TimeUnit.SECONDS),
                    requests.get(1).get(20, TimeUnit.SECONDS));
        } finally {
            threads.shutdownNow();
        }
    }

    private int waitingTransactions() {
        JdbcTemplate root = new JdbcTemplate(
                new DriverManagerDataSource(MYSQL.getJdbcUrl(), "root", MYSQL.getPassword()));
        return root.queryForObject(
                "SELECT COUNT(*) FROM information_schema.innodb_trx WHERE trx_state = 'LOCK WAIT'",
                Integer.class);
    }

    private void lockMedicine() {
        medicineRepository.findByIdAndUserForUpdate(medicine.getId(), alice).orElseThrow();
    }

    private ResultActions sell(User actor, String key, int quantity, String price) throws Exception {
        return send(actor, post("/ms/sales")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(saleBody(quantity, price)));
    }

    private String saleBody(int quantity, String price) {
        return """
                {"medicineId": %d, "quantity": %d, "unitPrice": %s}
                """.formatted(medicine.getId(), quantity, price);
    }

    private ResultActions preview(User actor, int quantity) throws Exception {
        return send(actor, get("/ms/sales/preview")
                .param("medicineId", medicine.getId().toString())
                .param("quantity", String.valueOf(quantity)));
    }

    private ResultActions changeStock(Integer batchId, String type, int change) throws Exception {
        return send(alice, post("/ms/batches/{id}/stock", batchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"type": "%s", "quantityChange": %d, "reason": "Test"}
                        """.formatted(type, change)));
    }

    private ResultActions send(User actor, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", bearer(actor)));
    }

    private Integer saleId(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(response.getContentAsString(), "$.id");
    }

    private int stock(Integer batchId) {
        return batchRepository.findById(batchId).orElseThrow().getQuantity();
    }

    private Medicine saveMedicine(User owner) {
        Medicine saved = new Medicine();
        saved.setUser(owner);
        saved.setName("Paracetamol");
        saved.setCompanyName("Cipla");
        return medicineRepository.save(saved);
    }

    private Integer saveBatch(String number, LocalDate expiryDate, int quantity) {
        MedicineBatch batch = new MedicineBatch();
        batch.setMedicine(medicine);
        batch.setBatchNumber(number);
        batch.setDealerName("Dealer");
        batch.setPurchaseRate(new BigDecimal("8.00"));
        batch.setExpiryDate(expiryDate);
        batch.setQuantity(quantity);
        return batchRepository.save(batch).getId();
    }
}