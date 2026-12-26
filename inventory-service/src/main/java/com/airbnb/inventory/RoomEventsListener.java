package com.airbnb.inventory;

import com.airbnb.inventory.dto.InventoryInitializeRequest;
import com.airbnb.inventory.service.InventoryService;
import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RoomEventsListener {
  private final Messages messages;
  private final ObjectMapper json;
  private final InventoryService service;
  private final JdbcTemplate db;

  @KafkaListener(topics = RoomEvent.TOPIC)
  @Transactional
  public void receive(String payload) throws Exception {
    RoomEvent e = json.readValue(payload, RoomEvent.class);
    if (!java.util.Set.of("ROOM_CREATED", "ROOM_OPENED", "ROOM_CLOSED").contains(e.type()))
      throw new IllegalArgumentException("Unknown room event");
    if (!messages.firstRoom(e)) return;
    if (!e.type().equals("ROOM_CLOSED")) {
      InventoryInitializeRequest r = new InventoryInitializeRequest();
      r.setHotelId(e.hotelId());
      r.setRoomId(e.roomId());
      r.setCity(e.city());
      r.setTotalCount(e.totalCount());
      r.setBasePrice(e.basePrice());
      service.initializeRoom(r);
    }
    db.queryForList("SELECT room_id FROM room_gate WHERE room_id=? FOR UPDATE", e.roomId());
    // Flush JPA inserts before JDBC updates inside the same JPA transaction.
    entityManager.flush();
    db.update(
        "UPDATE inventory SET closed=?,updated_at=now() WHERE room_id=? AND hotel_id=?",
        e.type().equals("ROOM_CLOSED") || !e.active(),
        e.roomId(),
        e.hotelId());
  }

  @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
}
