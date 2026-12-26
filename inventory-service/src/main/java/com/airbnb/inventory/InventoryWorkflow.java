package com.airbnb.inventory;

import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryWorkflow {
  private final JdbcTemplate db;
  private final Messages messages;
  private final ObjectMapper json;

  public InventoryWorkflow(JdbcTemplate db, Messages messages, ObjectMapper json) {
    this.db = db;
    this.messages = messages;
    this.json = json;
  }

  @KafkaListener(topics = Event.COMMANDS)
  @Transactional
  public void receive(String payload) throws Exception {
    Event e = json.readValue(payload, Event.class);
    if (!Set.of("RESERVE", "CONFIRM", "RELEASE").contains(e.type()))
      throw new IllegalArgumentException("Unknown command");
    if (!messages.first(e)) return;
    if (e.type().equals("RESERVE")) {
      reserve(e);
      return;
    }
    var rows =
        db.queryForList("SELECT * FROM reservation WHERE booking_id=? FOR UPDATE", e.bookingId());
    if (rows.isEmpty())
      throw new IllegalStateException("Reservation command arrived before RESERVE");
    var r = rows.get(0);
    lockRoom(((Number) r.get("room_id")).longValue());
    String status = (String) r.get("status");
    if (e.type().equals("RELEASE")) {
      if (status.equals("HELD") || status.equals("CONFIRMED"))
        adjust(r, status.equals("HELD") ? "reserved_count" : "booked_count", -1);
      db.update("UPDATE reservation SET status='RELEASED' WHERE booking_id=?", e.bookingId());
      messages.send(Event.RESULTS, e.result("RELEASED", null, null));
      return;
    }
    if (status.equals("CONFIRMED")) {
      messages.send(Event.RESULTS, e.result("CONFIRMED", (BigDecimal) r.get("amount"), null));
      return;
    }
    if (!status.equals("HELD") || expired(r)) {
      if (status.equals("HELD")) {
        adjust(r, "reserved_count", -1);
        db.update("UPDATE reservation SET status='EXPIRED' WHERE booking_id=?", e.bookingId());
      }
      messages.send(
          Event.RESULTS, e.result("EXPIRED", null, "Hold expired or is no longer available"));
      return;
    }
    adjust(r, "reserved_count", -1);
    adjust(r, "booked_count", 1);
    db.update("UPDATE reservation SET status='CONFIRMED' WHERE booking_id=?", e.bookingId());
    messages.send(Event.RESULTS, e.result("CONFIRMED", (BigDecimal) r.get("amount"), null));
  }

  private void reserve(Event e) {
    // Commands are keyed by bookingId. Inbox + reservation PK make redelivery safe.
    if (!db.queryForList("SELECT booking_id FROM reservation WHERE booking_id=?", e.bookingId())
        .isEmpty()) return;
    String reason = null;
    List<LocalDate> days = List.of();
    try {
      days = Stay.nights(e.checkIn(), e.checkOut(), e.rooms());
    } catch (IllegalArgumentException ex) {
      reason = "Invalid or past stay";
    }
    var gate =
        db.queryForList("SELECT hotel_id FROM room_gate WHERE room_id=? FOR UPDATE", e.roomId());
    if (gate.isEmpty() || ((Number) gate.get(0).get("hotel_id")).longValue() != e.hotelId())
      reason = "Room calendar not configured for hotel";
    var stock =
        db.queryForList(
            "SELECT * FROM inventory WHERE room_id=? AND date>=? AND date<? ORDER BY date",
            e.roomId(),
            e.checkIn(),
            e.checkOut());
    if (stock.size() != days.size()
        || stock.stream()
            .anyMatch(
                r ->
                    (Boolean) r.get("closed")
                        || !Stay.available(
                            (Integer) r.get("total_count"),
                            (Integer) r.get("reserved_count"),
                            (Integer) r.get("booked_count"),
                            e.rooms()))) reason = "Insufficient availability for complete stay";
    BigDecimal amount =
        reason == null
            ? stock.stream()
                .map(r -> (BigDecimal) r.get("price"))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BigDecimal.valueOf(e.rooms()))
            : null;
    db.update(
        "INSERT INTO reservation VALUES(?,?,?,?,?,?,?,?,now()+interval '10 minutes')",
        e.bookingId(),
        e.hotelId(),
        e.roomId(),
        e.checkIn(),
        e.checkOut(),
        e.rooms(),
        reason == null ? "HELD" : "REJECTED",
        amount);
    if (reason == null)
      db.update(
          "UPDATE inventory SET reserved_count=reserved_count+? WHERE room_id=? AND date>=? AND"
              + " date<?",
          e.rooms(),
          e.roomId(),
          e.checkIn(),
          e.checkOut());
    messages.send(
        Event.RESULTS, e.result(reason == null ? "RESERVED" : "REJECTED", amount, reason));
  }

  private void lockRoom(long room) {
    db.queryForList("SELECT room_id FROM room_gate WHERE room_id=? FOR UPDATE", room);
  }

  private boolean expired(Map<String, Object> r) {
    return db.queryForObject(
        "SELECT expires_at<=now() FROM reservation WHERE booking_id=?",
        Boolean.class,
        r.get("booking_id"));
  }

  private void adjust(Map<String, Object> r, String field, int direction) {
    if (!Set.of("reserved_count", "booked_count").contains(field))
      throw new IllegalArgumentException();
    db.update(
        "UPDATE inventory SET " + field + "=" + field + "+? WHERE room_id=? AND date>=? AND date<?",
        direction * (Integer) r.get("rooms"),
        r.get("room_id"),
        r.get("check_in"),
        r.get("check_out"));
  }

  @Transactional
  public void expire(Long bookingId) {
    var rows =
        db.queryForList("SELECT * FROM reservation WHERE booking_id=? FOR UPDATE", bookingId);
    if (rows.isEmpty()) return;
    var r = rows.get(0);
    if (!r.get("status").equals("HELD") || !expired(r)) return;
    lockRoom(((Number) r.get("room_id")).longValue());
    adjust(r, "reserved_count", -1);
    db.update("UPDATE reservation SET status='EXPIRED' WHERE booking_id=?", bookingId);
    Event e =
        Event.command(
            "RESERVE",
            bookingId,
            ((Number) r.get("hotel_id")).longValue(),
            ((Number) r.get("room_id")).longValue(),
            ((java.sql.Date) r.get("check_in")).toLocalDate(),
            ((java.sql.Date) r.get("check_out")).toLocalDate(),
            (Integer) r.get("rooms"));
    messages.send(Event.RESULTS, e.result("EXPIRED", null, "Ten-minute hold expired"));
  }
}
