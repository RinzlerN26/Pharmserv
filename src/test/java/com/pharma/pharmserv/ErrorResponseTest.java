package com.pharma.pharmserv;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.pharma.pharmserv.Enums.Role;

@SuppressWarnings("null")
class ErrorResponseTest extends IntegrationTestBase {

    private static final String LIST_URL = "/ms/pharma/get-user-pharma-entries";
    private static final String SIGNUP_URL = "/ms/user/create-new-user";

    private String userToken;

    @BeforeEach
    void setUp() {
        userToken = bearer(saveUser("alice", Role.USER));
    }

    @Test
    void missingOrInvalidTokenGives401() throws Exception {
        String message = "Please sign in to continue.";
        expectError(get(LIST_URL), 401, message);
        expectError(get(LIST_URL).header("Authorization", "Bearer not-a-token"), 401, message);
    }

    @Test
    void adminOnlyPagesGive403ToUsers() throws Exception {
        String message = "You do not have permission to do this.";
        expectError(asUser(get("/ms/user/get-all-users")), 403, message);
        expectError(asUser(get("/ms/pharma/get-all-pharma-entries")), 403, message);
        expectError(asUser(delete("/ms/user/delete-user/1")), 403, message);
    }

    @Test
    void invalidFieldsGive400WithAllMessages() throws Exception {
        expectError(signup("""
                {"userId": "newuser", "userName": "New", "userEmail": "wrong", "userPass": "short"}
                """), 400, "Invalid email, Password must be at least 8 characters");
    }

    @Test
    void brokenJsonGives400() throws Exception {
        expectError(signup("{not json"), 400, "Request body is missing or not valid JSON.");
    }

    @Test
    void invalidPageOrSizeGives400() throws Exception {
        expectError(asUser(get(LIST_URL).param("size", "101")), 400, "Size cannot be more than 100");
        expectError(asUser(get(LIST_URL).param("page", "0")), 400, "Page must be at least 1");
    }

    @Test
    void unknownUrlGives404AndWrongMethodGives405() throws Exception {
        mvc.perform(asUser(get("/ms/does-not-exist")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(asUser(delete(LIST_URL)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    private MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", userToken);
    }

    private MockHttpServletRequestBuilder signup(String json) {
        return post(SIGNUP_URL).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private void expectError(MockHttpServletRequestBuilder request, int code, String message) throws Exception {
        mvc.perform(request)
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}