package com.pharma.pharmserv.Services;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bucket;

@Service
public class RateLimitService {

    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(10))
            .maximumSize(100_000)
            .build();

    private final long loginPerMinute;
    private final long signupPerMinute;
    private final long userPerMinute;

    public RateLimitService(
            @Value("${rate-limit.login-per-minute}") long loginPerMinute,
            @Value("${rate-limit.signup-per-minute}") long signupPerMinute,
            @Value("${rate-limit.user-per-minute}") long userPerMinute) {

        this.loginPerMinute = loginPerMinute;
        this.signupPerMinute = signupPerMinute;
        this.userPerMinute = userPerMinute;
    }

    public boolean allowLogin(String clientIp) {
        return tryConsume("login:" + clientIp, loginPerMinute);
    }

    public boolean allowSignup(String clientIp) {
        return tryConsume("signup:" + clientIp, signupPerMinute);
    }

    public boolean allowUser(String userStringId) {
        return tryConsume("user:" + userStringId, userPerMinute);
    }

    private boolean tryConsume(String key, long perMinute) {
        return buckets.get(key, k -> createBucket(perMinute)).tryConsume(1);
    }

    private Bucket createBucket(long perMinute) {
        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(perMinute)
                        .refillGreedy(perMinute, Duration.ofMinutes(1)))
                .build();
    }
}