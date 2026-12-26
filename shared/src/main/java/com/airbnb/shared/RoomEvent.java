package com.airbnb.shared;

import java.math.BigDecimal;
import java.util.UUID;

public record RoomEvent(
    UUID eventId,
    int version,
    String type,
    Long hotelId,
    Long roomId,
    String city,
    Integer totalCount,
    BigDecimal basePrice,
    boolean active) {
  public static final String TOPIC = "airbnb.rooms.v1";
}
