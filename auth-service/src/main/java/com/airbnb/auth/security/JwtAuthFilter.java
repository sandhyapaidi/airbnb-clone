package com.airbnb.auth.security;

import com.airbnb.auth.entity.User;
import com.airbnb.auth.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

  private final JwtService jwtService;

  private final UserRepository userRepository;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    try {

      String requestTokenHeader = request.getHeader("Authorization");

      if (requestTokenHeader == null || !requestTokenHeader.startsWith("Bearer ")) {

        filterChain.doFilter(request, response);
        return;
      }

      String token = requestTokenHeader.substring(7);

      Long userId = jwtService.getUserIdFromToken(token);

      if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {

        User user = userRepository.findById(userId).orElse(null);

        if (user != null) {

          UsernamePasswordAuthenticationToken authenticationToken =
              new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

          authenticationToken.setDetails(
              new WebAuthenticationDetailsSource().buildDetails(request));

          SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
      }

      filterChain.doFilter(request, response);

    } catch (JwtException ex) {

      // Let the exception handler/security layer deal with it.
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
  }
}
