package com.airbnb.shared;

import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(org.springframework.core.Ordered.LOWEST_PRECEDENCE)
public class CommonErrors {
  @ExceptionHandler(IllegalStateException.class)
  ResponseEntity<?> conflict(IllegalStateException e) {
    return ResponseEntity.status(409).body(java.util.Map.of("message", e.getMessage()));
  }

  @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
  ResponseEntity<?> denied() {
    return ResponseEntity.status(403).body(java.util.Map.of("message", "Access denied"));
  }
}
