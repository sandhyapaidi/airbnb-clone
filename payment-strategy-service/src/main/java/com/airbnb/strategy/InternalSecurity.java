package com.airbnb.strategy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class InternalSecurity {
  @Bean
  SecurityFilterChain internal(HttpSecurity http, @Value("${app.service-token}") String token)
      throws Exception {
    if (token.length() < 32)
      throw new IllegalStateException("PAYMENT_SERVICE_TOKEN must have at least 32 characters");
    return http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers("/actuator/health", "/internal/operations")
                    .permitAll()
                    .anyRequest()
                    .denyAll())
        .addFilterBefore(
            new OncePerRequestFilter() {
              protected void doFilterInternal(
                  jakarta.servlet.http.HttpServletRequest request,
                  jakarta.servlet.http.HttpServletResponse response,
                  jakarta.servlet.FilterChain chain)
                  throws java.io.IOException, jakarta.servlet.ServletException {
                if (request.getRequestURI().equals("/internal/operations")) {
                  String supplied = request.getHeader("X-Service-Token");
                  if (supplied == null
                      || !MessageDigest.isEqual(
                          token.getBytes(StandardCharsets.UTF_8),
                          supplied.getBytes(StandardCharsets.UTF_8))) {
                    response.setStatus(401);
                    return;
                  }
                }
                chain.doFilter(request, response);
              }
            },
            UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
