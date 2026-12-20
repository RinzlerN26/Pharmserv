package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "rate-limit.login-per-minute=2",
        "rate-limit.signup-per-minute=2",
        "rate-limit.user-per-minute=2"
})
class RateLimitTest extends IntegrationTestBase {

    @Autowired
    private TestRestTemplate http;

    @Test
    void loginIsLimitedPerIp() {
        assertThat(login("9.9.9.1")).isEqualTo(401);
        assertThat(login("9.9.9.1")).isEqualTo(401);
        assertThat(login("9.9.9.1")).isEqualTo(429);

        assertThat(login("9.9.9.2")).isEqualTo(401);
    }

    @Test
    void fakeForwardedIpDoesNotAvoidTheLimit() {
        assertThat(login("1.1.1.1, 9.9.9.3")).isEqualTo(401);
        assertThat(login("1.1.1.2, 9.9.9.3")).isEqualTo(401);
        assertThat(login("1.1.1.3, 9.9.9.3")).isEqualTo(429);
    }

    @Test
    void signupIsLimitedPerIp() {
        assertThat(signup("9.9.9.4")).isEqualTo(400);
        assertThat(signup("9.9.9.4")).isEqualTo(400);
        assertThat(signup("9.9.9.4")).isEqualTo(429);
    }

    @Test
    void signedInRequestsAreLimitedPerUser() {
        User alice = saveUser("alice", Role.USER);
        User bob = saveUser("bobby", Role.USER);

        assertThat(listEntries(alice)).isEqualTo(200);
        assertThat(listEntries(alice)).isEqualTo(200);
        assertThat(listEntries(alice)).isEqualTo(429);

        assertThat(listEntries(bob)).isEqualTo(200);
    }

    private int login(String forwardedFor) {
        return post("/ms/auth/login", forwardedFor, """
                {"userStringId": "nobody", "userPass": "wrong"}
                """);
    }

    private int signup(String forwardedFor) {
        return post("/ms/user/create-new-user", forwardedFor, "{}");
    }

    private int post(String url, String forwardedFor, String json) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Forwarded-For", forwardedFor);
        return http.postForEntity(url, new HttpEntity<>(json, headers), String.class)
                .getStatusCode().value();
    }

    private int listEntries(User user) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", bearer(user));
        return http.exchange("/ms/pharma/get-user-pharma-entries", HttpMethod.GET,
                new HttpEntity<>(headers), String.class)
                .getStatusCode().value();
    }
}