package com.pharma.pharmserv.Services;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.pharma.pharmserv.Enums.Role;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {

    private static final String KEY = "dGVzdC1vbmx5LWtleS10ZXN0LW9ubHkta2V5LXRlc3Qtb25seS1rZXk=";
    private static final String OTHER_KEY = "b3RoZXIta2V5LW90aGVyLWtleS1vdGhlci1rZXktb3RoZXIta2V5";

    private final JwtService jwtService = serviceWithKey(KEY);

    @Test
    void tokenCarriesUserIdAndRole() {
        String token = jwtService.generateToken("alice", Role.ADMIN);

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserStringId(token)).isEqualTo("alice");
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = serviceWithKey(OTHER_KEY).generateToken("alice", Role.ADMIN);

        assertThat(jwtService.validateToken(token)).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = Jwts.builder()
                .setSubject("alice")
                .setExpiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY)))
                .compact();

        assertThat(jwtService.validateToken(token)).isFalse();
    }

    @Test
    void unsignedTokenIsRejected() {
        String token = Jwts.builder().setSubject("alice").claim("role", "ADMIN").compact();

        assertThat(jwtService.validateToken(token)).isFalse();
    }

    private static JwtService serviceWithKey(String key) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", key);
        return service;
    }
}