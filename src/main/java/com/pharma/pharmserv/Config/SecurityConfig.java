package com.pharma.pharmserv.Config;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import com.pharma.pharmserv.Filter.JwtAuthFilter;
import com.pharma.pharmserv.Filter.LoginRateLimitFilter;
import com.pharma.pharmserv.Filter.UserRateLimitFilter;
import com.pharma.pharmserv.Repositories.UserRepository;
import com.pharma.pharmserv.Services.JwtService;
import com.pharma.pharmserv.Services.RateLimitService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Objects;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

        @Autowired
        private JwtService jwtService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private RateLimitService rateLimitService;

        @Autowired
        @Qualifier("handlerExceptionResolver")
        private HandlerExceptionResolver exceptionResolver;

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
                http.cors(cors -> cors.configurationSource(request -> {
                        var corsConfig = new org.springframework.web.cors.CorsConfiguration();
                        corsConfig.setAllowedOrigins(List.of("http://localhost:4200", "http://localhost"));
                        corsConfig.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                        corsConfig.setAllowedHeaders(List.of("*"));
                        corsConfig.setAllowCredentials(true);
                        return corsConfig;
                }))
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/ms",
                                                                "/ms/auth/login",
                                                                "/ms/user/create-new-user",
                                                                "/ms/docs",
                                                                "/ms/docs/**",
                                                                "/ms/swagger-ui/**",
                                                                "/ms/api-docs",
                                                                "/ms/api-docs/**")
                                                .permitAll()
                                                .requestMatchers(
                                                                "/ms/user/get-all-users",
                                                                "/ms/user/delete-user/**")
                                                .hasRole("ADMIN")
                                                .anyRequest().authenticated())
                                .exceptionHandling(errors -> errors
                                                .authenticationEntryPoint(this::sendError)
                                                .accessDeniedHandler(this::sendError))
                                .addFilterBefore(
                                                new JwtAuthFilter(jwtService, userRepository, exceptionResolver),
                                                UsernamePasswordAuthenticationFilter.class)
                                .addFilterBefore(
                                                new LoginRateLimitFilter(rateLimitService, exceptionResolver),
                                                JwtAuthFilter.class)
                                .addFilterAfter(
                                                new UserRateLimitFilter(rateLimitService, exceptionResolver),
                                                JwtAuthFilter.class);

                return http.build();
        }

        private void sendError(HttpServletRequest request, HttpServletResponse response, Exception ex) {
                exceptionResolver.resolveException(
                                Objects.requireNonNull(request),
                                Objects.requireNonNull(response),
                                null,
                                Objects.requireNonNull(ex));
        }
}
