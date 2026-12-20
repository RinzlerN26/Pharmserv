package com.pharma.pharmserv.Filter;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Services.RateLimitService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class UserRateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final HandlerExceptionResolver exceptionResolver;

    public UserRateLimitFilter(RateLimitService rateLimitService, HandlerExceptionResolver exceptionResolver) {
        this.rateLimitService = rateLimitService;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || rateLimitService.allowUser(authentication.getName())) {
            filterChain.doFilter(request, response);
            return;
        }

        exceptionResolver.resolveException(request, response, null, new CustomServiceException(
                HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please try again in a minute."));
    }
}