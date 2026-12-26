package com.airbnb.shared;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.messaging", havingValue = "true")
public class Messages {
  private final JdbcTemplate db;
  private final ObjectMapper json;

  public Messages(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public void send(String topic, Event e) {
    try {
      db.update(
          "INSERT INTO outbox(event_id,topic,aggregate_key,payload) VALUES(?,?,?,?)",
          e.eventId(),
          topic,
          e.bookingId().toString(),
          json.writeValueAsString(e));
    } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
      throw new IllegalStateException(ex);
    }
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public boolean first(Event e) {
    if (e.version() != 1 || e.eventId() == null || e.bookingId() == null)
      throw new IllegalArgumentException("Unsupported or invalid event");
    return db.update("INSERT INTO inbox(event_id) VALUES(?) ON CONFLICT DO NOTHING", e.eventId())
        == 1;
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public void room(RoomEvent e) {
    try {
      db.update(
          "INSERT INTO outbox(event_id,topic,aggregate_key,payload) VALUES(?,?,?,?)",
          e.eventId(),
          RoomEvent.TOPIC,
          e.roomId().toString(),
          json.writeValueAsString(e));
    } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
      throw new IllegalStateException(ex);
    }
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public boolean firstRoom(RoomEvent e) {
    if (e.version() != 1) throw new IllegalArgumentException("Unknown room event version");
    return db.update("INSERT INTO inbox(event_id) VALUES(?) ON CONFLICT DO NOTHING", e.eventId())
        == 1;
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public void payment(String topic, PaymentEvent e) {
    try {
      db.update(
          "INSERT INTO outbox(event_id,topic,aggregate_key,payload) VALUES(?,?,?,?)",
          e.eventId(),
          topic,
          e.bookingId().toString(),
          json.writeValueAsString(e));
    } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
      throw new IllegalStateException(ex);
    }
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
  public boolean firstPayment(PaymentEvent e) {
    if (e.version() != 1
        || e.eventId() == null
        || e.bookingId() == null
        || e.userId() == null
        || e.amount() == null
        || e.amount().signum() <= 0
        || !"INR".equals(e.currency())) throw new IllegalArgumentException("Invalid payment event");
    return db.update("INSERT INTO inbox(event_id) VALUES(?) ON CONFLICT DO NOTHING", e.eventId())
        == 1;
  }
}
