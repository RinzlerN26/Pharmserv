package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;

@SuppressWarnings("null")
class AuthApiTest extends IntegrationTestBase {

        @Test
        void tokenFromLoginOpensProtectedPages() throws Exception {
                saveUser("alice", Role.USER);

                String body = login("alice", PASSWORD)
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                String token = JsonPath.read(body, "$.token");

                mvc.perform(get("/ms/medicines")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void loginDoesNotRevealWhetherTheUserExists() throws Exception {
                saveUser("alice", Role.USER);

                login("alice", "wrong-password")
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.message").value("Invalid credentials."));
                login("nobody", "wrong-password")
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.message").value("Invalid credentials."));
        }

        @Test
        void signupHashesPasswordAndIgnoresRequestedRole() throws Exception {
                signup("newuser", "new@example.com").andExpect(status().isCreated());

                User saved = userRepository.findByUserId("newuser").orElseThrow();
                assertThat(saved.getRole()).isEqualTo(Role.USER);
                assertThat(passwordEncoder.matches("password1", saved.getUserPass())).isTrue();
        }

        @Test
        void signupRejectsDuplicateUserIdAndEmail() throws Exception {
                saveUser("alice", Role.USER);

                signup("alice", "other@example.com")
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.message").value("User ID already exists."));
                signup("other", "alice@example.com")
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.message").value("Email already exists."));
        }

        private ResultActions login(String userId, String password) throws Exception {
                return mvc.perform(post("/ms/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"userStringId": "%s", "userPass": "%s"}
                                                """.formatted(userId, password)));
        }

        private ResultActions signup(String userId, String email) throws Exception {
                return mvc.perform(post("/ms/user/create-new-user")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"userId": "%s", "userName": "New", "userEmail": "%s",
                                                 "userPass": "password1", "role": "ADMIN"}
                                                """.formatted(userId, email)));
        }
}