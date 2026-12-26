package com.airbnb.auth.security;

import com.airbnb.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  @Value("${jwt.secretKey}")
  private String jwtSecretKey;

  private SecretKey getSecretKey() {

    return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
  }

  public String generateAccessToken(User user) {

    return Jwts.builder()
        .issuer("airbnb-auth")
        .subject(user.getId().toString())
        .claim("token_type", "access")
        .claim("email", user.getEmail())
        .claim("roles", user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()))
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 1000L * 60 * 10))
        .signWith(getSecretKey(), Jwts.SIG.HS256)
        .compact();
  }

  public String generateRefreshToken(User user) {

    return Jwts.builder()
        .claim("token_type", "refresh")
        .issuer("airbnb-auth")
        .subject(user.getId().toString())
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 30 * 6))
        .signWith(getSecretKey(), Jwts.SIG.HS256)
        .compact();
  }

  public Long getUserIdFromRefreshToken(String token) {
    return parse(token, "refresh");
  }

  public Long getUserIdFromToken(String token) {
    return parse(token, "access");
  }

  private Long parse(String token, String purpose) {

    Claims claims =
        Jwts.parser()
            .verifyWith(getSecretKey())
            .requireIssuer("airbnb-auth")
            .require("token_type", purpose)
            .build()
            .parseSignedClaims(token)
            .getPayload();

    return Long.valueOf(claims.getSubject());
  }
}
