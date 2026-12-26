package com.airbnb.auth.security;

import static org.junit.jupiter.api.Assertions.*;

import com.airbnb.auth.entity.*;
import java.util.Set;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

class JwtPurposeTest {
  private JwtService service;
  private User user;

  @BeforeEach
  void setup() {
    service = new JwtService();
    ReflectionTestUtils.setField(
        service, "jwtSecretKey", "a-test-secret-of-at-least-thirty-two-bytes");
    user = new User();
    user.setId(17L);
    user.setEmail("a@example.com");
    user.setRoles(Set.of(Role.GUEST));
  }

  @Test
  void accessContainsNumericIdentity() {
    assertEquals(17L, service.getUserIdFromToken(service.generateAccessToken(user)));
  }

  @Test
  void refreshIsNotAnAccessToken() {
    assertThrows(
        io.jsonwebtoken.JwtException.class,
        () -> service.getUserIdFromToken(service.generateRefreshToken(user)));
  }

  @Test
  void accessCannotBeUsedToRefresh() {
    assertThrows(
        io.jsonwebtoken.JwtException.class,
        () -> service.getUserIdFromRefreshToken(service.generateAccessToken(user)));
    assertEquals(17L, service.getUserIdFromRefreshToken(service.generateRefreshToken(user)));
  }
}
