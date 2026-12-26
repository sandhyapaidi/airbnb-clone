package com.airbnb.shared;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentEvent(
    UUID eventId,
    int version,
    String type,
    Long bookingId,
    Long userId,
    BigDecimal amount,
    String currency,
    String provider,
    String reason) {
  public static final String COMMANDS = "airbnb.payment.commands.v1",
      RESULTS = "airbnb.payment.results.v1";

  public static PaymentEvent command(
      String type, Long bookingId, Long userId, BigDecimal amount, String provider) {
    return new PaymentEvent(
        UUID.randomUUID(), 1, type, bookingId, userId, amount, "INR", provider, null);
  }

  public PaymentEvent result(String type, String reason) {
    return new PaymentEvent(
        UUID.randomUUID(), 1, type, bookingId, userId, amount, currency, provider, reason);
  }
}
