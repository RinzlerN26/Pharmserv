package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Repositories.UserRepository;
import com.pharma.pharmserv.Services.JwtService;

class UserAccessTest extends IntegrationTestBase {

    private static final String OLD_PASSWORD = "old-password";
    private static final String NEW_PASSWORD = "new-password";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User alice;
    private User bob;
    private User admin;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        alice = saveUser("alice", Role.USER);
        bob = saveUser("bobby", Role.USER);
        admin = saveUser("admin", Role.ADMIN);
    }

    @Test
    void userCanViewOwnProfile() throws Exception {
        viewProfile(alice, "alice")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userEmail").value("alice@example.com"));
    }

    @Test
    void userCannotViewAnotherProfile() throws Exception {
        viewProfile(alice, "bobby").andExpect(status().isForbidden());
    }

    @Test
    void adminCanViewAnyProfile() throws Exception {
        viewProfile(admin, "bobby").andExpect(status().isOk());
    }

    @Test
    void userCannotChangeAnotherUsersPassword() throws Exception {
        update(alice, admin, """
                {"userPass": "new-password"}
                """).andExpect(status().isForbidden());

        assertPassword(admin, OLD_PASSWORD);
    }

    @Test
    void userCanUpdateOwnName() throws Exception {
        update(alice, alice, """
                {"userName": "Alice Updated"}
                """).andExpect(status().isNoContent());

        assertThat(reload(alice).getUserName()).isEqualTo("Alice Updated");
    }

    @Test
    void ownPasswordChangeNeedsCurrentPassword() throws Exception {
        update(alice, alice, """
                {"userPass": "new-password"}
                """).andExpect(status().isBadRequest());

        update(alice, alice, """
                {"userPass": "new-password", "currentPassword": "wrong-password"}
                """).andExpect(status().isBadRequest());

        assertPassword(alice, OLD_PASSWORD);
    }

    @Test
    void ownPasswordChangeWorksWithCurrentPassword() throws Exception {
        update(alice, alice, """
                {"userPass": "new-password", "currentPassword": "old-password"}
                """).andExpect(status().isNoContent());

        assertPassword(alice, NEW_PASSWORD);
    }

    @Test
    void adminCanResetAnotherUsersPassword() throws Exception {
        update(admin, bob, """
                {"userPass": "new-password"}
                """).andExpect(status().isNoContent());

        assertPassword(bob, NEW_PASSWORD);
    }

    @Test
    void userIdCannotBeChanged() throws Exception {
        update(alice, alice, """
                {"userId": "hacker"}
                """).andExpect(status().isNoContent());

        assertThat(reload(alice).getUserId()).isEqualTo("alice");
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        update(alice, alice, """
                {"userEmail": "bobby@example.com"}
                """).andExpect(status().isConflict());
    }

    @Test
    void keepingOwnEmailIsAllowed() throws Exception {
        update(alice, alice, """
                {"userEmail": "alice@example.com"}
                """).andExpect(status().isNoContent());
    }

    private ResultActions viewProfile(User actor, String targetUserId) throws Exception {
        return mvc.perform(get("/ms/user/get-user-details/{id}", targetUserId)
                .header("Authorization", bearer(actor)));
    }

    private ResultActions update(User actor, User target, String json) throws Exception {
        return mvc.perform(patch("/ms/user/update-user/{id}", target.getId())
                .header("Authorization", bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getUserId(), user.getRole());
    }

    private User reload(User user) {
        return userRepository.findById(user.getId()).orElseThrow();
    }

    private void assertPassword(User user, String rawPassword) {
        assertThat(passwordEncoder.matches(rawPassword, reload(user).getUserPass())).isTrue();
    }

    private User saveUser(String userId, Role role) {
        User user = new User();
        user.setUserId(userId);
        user.setUserName(userId);
        user.setUserEmail(userId + "@example.com");
        user.setUserPass(passwordEncoder.encode(OLD_PASSWORD));
        user.setRole(role);
        return userRepository.save(user);
    }
}