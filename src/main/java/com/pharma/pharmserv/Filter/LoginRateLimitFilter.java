package com.pharma.pharmserv.Filter;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.UrlPathHelper;

import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Services.RateLimitService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final HandlerExceptionResolver exceptionResolver;

    public LoginRateLimitFilter(RateLimitService rateLimitService, HandlerExceptionResolver exceptionResolver) {
        this.rateLimitService = rateLimitService;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        String clientIp = request.getRemoteAddr();

        boolean allowed = switch (path) {
            case "/ms/auth/login" -> rateLimitService.allowLogin(clientIp);
            case "/ms/user/create-new-user" -> rateLimitService.allowSignup(clientIp);
            default -> true;
        };

        if (allowed) {
            filterChain.doFilter(request, response);
            return;
        }

        exceptionResolver.resolveException(request, response, null, new CustomServiceException(
                HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Please try again in a minute."));
    }
}