package com.airbnb.hotel.service;

import com.airbnb.hotel.entity.*;
import com.airbnb.shared.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RoomEvents {
  private final Messages messages;

  public void publish(String type, Room room) {
    Hotel h = room.getHotel();
    messages.room(
        new RoomEvent(
            java.util.UUID.randomUUID(),
            1,
            type,
            h.getId(),
            room.getId(),
            h.getCity(),
            room.getTotalCount(),
            room.getBasePrice(),
            h.getActive()));
  }
}
