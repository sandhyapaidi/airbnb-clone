package com.airbnb.payment;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/payments")
public class PaymentController {
  private final JdbcTemplate db;

  public PaymentController(JdbcTemplate db) {
    this.db = db;
  }

  @GetMapping("/bookings/{id}")
  public Map<String, Object> get(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
    var rows =
        db.queryForList(
            "SELECT * FROM payment WHERE booking_id=? AND user_id=?",
            id,
            Long.valueOf(jwt.getSubject()));
    if (rows.isEmpty())
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Payment not yet processed or not yours");
    return rows.get(0);
  }
}
