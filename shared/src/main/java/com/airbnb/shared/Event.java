package com.airbnb.shared;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record Event(
    UUID eventId,
    int version,
    String type,
    Long bookingId,
    Long hotelId,
    Long roomId,
    LocalDate checkIn,
    LocalDate checkOut,
    Integer rooms,
    BigDecimal amount,
    String reason) {
  public static final String COMMANDS = "airbnb.inventory.commands.v1",
      RESULTS = "airbnb.inventory.results.v1";

  public static Event command(
      String type,
      Long bookingId,
      Long hotelId,
      Long roomId,
      LocalDate in,
      LocalDate out,
      Integer rooms) {
    return new Event(
        UUID.randomUUID(), 1, type, bookingId, hotelId, roomId, in, out, rooms, null, null);
  }

  public Event result(String type, BigDecimal amount, String reason) {
    return new Event(
        UUID.randomUUID(),
        1,
        type,
        bookingId,
        hotelId,
        roomId,
        checkIn,
        checkOut,
        rooms,
        amount,
        reason);
  }
}
