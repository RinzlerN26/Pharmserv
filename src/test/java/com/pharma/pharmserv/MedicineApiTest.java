package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Repositories.MedicineBatchRepository;
import com.pharma.pharmserv.Repositories.MedicineRepository;

@SuppressWarnings("null")
class MedicineApiTest extends IntegrationTestBase {

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private MedicineBatchRepository batchRepository;

    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        alice = saveUser("alice", Role.USER);
        bob = saveUser("bobby", Role.USER);
    }

    @Test
    void decimalPriceIsSavedExactly() throws Exception {
        addBatch(alice, saveMedicine(alice, "Paracetamol"), "12.55").andExpect(status().isCreated());

        assertThat(batchRepository.findAll().getFirst().getPurchaseRate())
                .isEqualTo(new BigDecimal("12.55"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "12.555", "0", "-5", "123456789", "\"abc\"", "null" })
    void invalidPriceIsRejected(String price) throws Exception {
        addBatch(alice, saveMedicine(alice, "Paracetamol"), price).andExpect(status().isBadRequest());

        assertThat(batchRepository.count()).isZero();
    }

    @Test
    void userSeesOnlyOwnMedicines() throws Exception {
        saveMedicine(alice, "Paracetamol");
        saveMedicine(bob, "Ibuprofen");

        list(alice, "")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Paracetamol"));
        list(alice, "PARA").andExpect(jsonPath("$.totalElements").value(1));
        list(alice, "ibuprofen").andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void ownerCanUpdateMedicine() throws Exception {
        Integer id = saveMedicine(alice, "Paracetamol");

        update(alice, id).andExpect(status().isNoContent());

        assertThat(reload(id).getName()).isEqualTo("Renamed");
    }

    @Test
    void userCannotUseAnotherUsersMedicine() throws Exception {
        Integer id = saveMedicine(bob, "Ibuprofen");

        send(alice, get("/ms/medicines/{id}", id)).andExpect(status().isNotFound());
        update(alice, id).andExpect(status().isNotFound());
        remove(alice, id).andExpect(status().isNotFound());
        addBatch(alice, id, "10").andExpect(status().isNotFound());

        assertThat(reload(id).getName()).isEqualTo("Ibuprofen");
    }

    @Test
    void ownerCanDeleteAndSecondDeleteGives404() throws Exception {
        Integer id = saveMedicine(alice, "Paracetamol");

        remove(alice, id).andExpect(status().isNoContent());
        remove(alice, id).andExpect(status().isNotFound());
    }

    private ResultActions addBatch(User actor, Integer medicineId, String price) throws Exception {
        return send(actor, post("/ms/medicines/{id}/batches", medicineId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"batch": {"batchNumber": "B1", "dealerName": "Dealer",
                         "purchaseRate": %s, "expiryDate": "2030-12-31"}, "quantity": 5}
                        """.formatted(price)));
    }

    private ResultActions update(User actor, Integer id) throws Exception {
        return send(actor, put("/ms/medicines/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Renamed", "companyName": "Cipla", "lowStockLimit": 5}
                        """));
    }

    private ResultActions remove(User actor, Integer id) throws Exception {
        return send(actor, delete("/ms/medicines/{id}", id));
    }

    private ResultActions list(User actor, String search) throws Exception {
        return send(actor, get("/ms/medicines").param("search", search)).andExpect(status().isOk());
    }

    private ResultActions send(User actor, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", bearer(actor)));
    }

    private Integer saveMedicine(User owner, String name) {
        Medicine medicine = new Medicine();
        medicine.setUser(owner);
        medicine.setName(name);
        medicine.setCompanyName("Cipla");
        return medicineRepository.save(medicine).getId();
    }

    private Medicine reload(Integer id) {
        return medicineRepository.findById(id).orElseThrow();
    }
}