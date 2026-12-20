package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.pharma.pharmserv.Entities.Pharma;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Repositories.PharmaRepository;

@SuppressWarnings("null")
class PharmaApiTest extends IntegrationTestBase {

    @Autowired
    private PharmaRepository pharmaRepository;

    private User alice;
    private User bob;
    private User admin;

    @BeforeEach
    void setUp() {
        alice = saveUser("alice", Role.USER);
        bob = saveUser("bobby", Role.USER);
        admin = saveUser("admin", Role.ADMIN);
    }

    @Test
    void decimalPriceIsSavedExactly() throws Exception {
        add(alice, "12.55").andExpect(status().isCreated());

        Pharma saved = pharmaRepository.findAll().getFirst();
        assertThat(saved.getPurchaseRate()).isEqualTo(new BigDecimal("12.55"));
        assertThat(saved.getUserId()).isEqualTo(alice.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = { "12.555", "0", "-5", "123456789", "\"abc\"", "null" })
    void invalidPriceIsRejected(String price) throws Exception {
        add(alice, price).andExpect(status().isBadRequest());

        assertThat(pharmaRepository.count()).isZero();
    }

    @Test
    void userSeesOnlyOwnEntries() throws Exception {
        saveEntry(alice, "Paracetamol");
        saveEntry(bob, "Ibuprofen");

        list(alice, "get-user-pharma-entries", "")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medicineName").value("Paracetamol"));
        list(alice, "get-user-pharma-entries", "ibuprofen")
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void adminSeesAndSearchesAllEntries() throws Exception {
        saveEntry(alice, "Paracetamol");
        saveEntry(bob, "Ibuprofen");

        list(admin, "get-all-pharma-entries", "")
                .andExpect(jsonPath("$.totalElements").value(2));
        list(admin, "get-all-pharma-entries", "IBU")
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void updateChangesOnlyTheSentFields() throws Exception {
        Integer entryId = saveEntry(alice, "Paracetamol");

        update(alice, entryId).andExpect(status().isNoContent());

        Pharma updated = reload(entryId);
        assertThat(updated.getPurchaseRate()).isEqualTo(new BigDecimal("99.50"));
        assertThat(updated.getMedicineName()).isEqualTo("Paracetamol");
    }

    @Test
    void userCannotChangeAnotherUsersEntry() throws Exception {
        Integer entryId = saveEntry(bob, "Ibuprofen");

        update(alice, entryId).andExpect(status().isForbidden());
        remove(alice, entryId).andExpect(status().isForbidden());

        assertThat(reload(entryId).getPurchaseRate()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void ownerCanDeleteAndSecondDeleteGives404() throws Exception {
        Integer entryId = saveEntry(alice, "Paracetamol");

        remove(alice, entryId).andExpect(status().isNoContent());
        remove(alice, entryId).andExpect(status().isNotFound());
    }

    private ResultActions add(User actor, String price) throws Exception {
        return mvc.perform(post("/ms/pharma/add-pharma-entry")
                .header("Authorization", bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"medicineName": "Paracetamol", "companyName": "Cipla", "dealerName": "Dealer",
                         "purchaseRate": %s, "expiryDate": "2030-12-31"}
                        """.formatted(price)));
    }

    private ResultActions update(User actor, Integer entryId) throws Exception {
        return mvc.perform(patch("/ms/pharma/update-pharma-entry/{id}", entryId)
                .header("Authorization", bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"purchaseRate": 99.5}
                        """));
    }

    private ResultActions remove(User actor, Integer entryId) throws Exception {
        return mvc.perform(delete("/ms/pharma/delete-pharma-entry/{id}", entryId)
                .header("Authorization", bearer(actor)));
    }

    private ResultActions list(User actor, String path, String search) throws Exception {
        return mvc.perform(get("/ms/pharma/" + path)
                .param("search", search)
                .header("Authorization", bearer(actor)))
                .andExpect(status().isOk());
    }

    private Integer saveEntry(User owner, String medicineName) {
        Pharma entry = new Pharma();
        entry.setUser(owner);
        entry.setMedicineName(medicineName);
        entry.setCompanyName("Cipla");
        entry.setDealerName("Dealer");
        entry.setPurchaseRate(new BigDecimal("10.00"));
        entry.setExpiryDate(LocalDate.of(2030, 12, 31));
        return pharmaRepository.save(entry).getPharmaId();
    }

    private Pharma reload(Integer entryId) {
        return pharmaRepository.findById(entryId.intValue()).orElseThrow();
    }
}