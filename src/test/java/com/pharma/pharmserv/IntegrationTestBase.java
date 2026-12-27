package com.pharma.pharmserv;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;

import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Repositories.UserRepository;
import com.pharma.pharmserv.Services.JwtService;

@SpringBootTest
@TestPropertySource(properties = {
        "jwt.secret-key=dGVzdC1vbmx5LWtleS10ZXN0LW9ubHkta2V5LXRlc3Qtb25seS1rZXk=",
        "admin.bootstrap.enabled=false",
        "admin.bootstrap.password=unused-in-tests",
        "spring.jpa.show-sql=false",
        "rate-limit.login-per-minute=1000",
        "rate-limit.signup-per-minute=1000",
        "rate-limit.user-per-minute=1000"
})
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    protected static final String PASSWORD = "old-password";

    @SuppressWarnings("resource")
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.30")
            .withTmpFs(Map.of("/var/lib/mysql", "rw"))
            .withStartupTimeoutSeconds(300);

    static {
        MYSQL.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JwtService jwtService;

    @BeforeEach
    void clearDatabase() {
        userRepository.deleteAll();
    }

    protected User saveUser(String userId, Role role) {
        User user = new User();
        user.setUserId(userId);
        user.setUserName(userId);
        user.setUserEmail(userId + "@example.com");
        user.setUserPass(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        return userRepository.save(user);
    }

    protected String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getUserId(), user.getRole());
    }
}