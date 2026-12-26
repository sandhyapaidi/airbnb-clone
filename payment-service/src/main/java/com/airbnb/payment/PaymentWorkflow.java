package com.airbnb.payment;

import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentWorkflow {
  private final JdbcTemplate db;
  private final Messages messages;
  private final StrategyClient strategy;
  private final ObjectMapper json;

  public PaymentWorkflow(
      JdbcTemplate db, Messages messages, StrategyClient strategy, ObjectMapper json) {
    this.db = db;
    this.messages = messages;
    this.strategy = strategy;
    this.json = json;
  }

  @KafkaListener(topics = PaymentEvent.COMMANDS)
  @Transactional
  public void receive(String payload) throws Exception {
    PaymentEvent e = json.readValue(payload, PaymentEvent.class);
    if (!Set.of("PAY", "REFUND").contains(e.type())
        || !Set.of("MOCK_SUCCESS", "MOCK_DECLINE").contains(e.provider()))
      throw new IllegalArgumentException("Unsupported payment command/provider");
    if (!messages.firstPayment(e)) return;
    db.queryForList("SELECT pg_advisory_xact_lock(?)", e.bookingId());
    var rows =
        db.queryForList("SELECT * FROM payment WHERE booking_id=? FOR UPDATE", e.bookingId());
    Map<String, Object> old = rows.isEmpty() ? null : rows.get(0);
    if (old != null
        && (!old.get("user_id").equals(e.userId())
            || ((BigDecimal) old.get("amount")).compareTo(e.amount()) != 0
            || !old.get("provider").equals(e.provider())
            || !old.get("currency").equals(e.currency())))
      throw new IllegalStateException("Payment immutable fields do not match");
    String state = old == null ? null : (String) old.get("status");
    if (e.type().equals("PAY")) {
      if (old != null) {
        messages.payment(PaymentEvent.RESULTS, e.result(state, (String) old.get("reason")));
        return;
      }
      // Timeouts throw and roll back inbox/local state. Retry uses the SAME durable provider key.
      var result = strategy.execute("CHARGE", e);
      insert(e, result.status(), result.reference(), result.reason());
      messages.payment(PaymentEvent.RESULTS, e.result(result.status(), result.reason()));
      return;
    }
    if (state == null) {
      insert(e, "VOIDED", null, "Cancelled before any charge");
      messages.payment(PaymentEvent.RESULTS, e.result("VOIDED", "No charge to refund"));
      return;
    }
    if (state.equals("SUCCEEDED")) {
      var result = strategy.execute("REFUND", e);
      db.update(
          "UPDATE payment SET status='REFUNDED',reason=?,updated_at=now() WHERE booking_id=?",
          result.reason(),
          e.bookingId());
      messages.payment(PaymentEvent.RESULTS, e.result("REFUNDED", result.reason()));
      return;
    }
    // FAILED means no money moved; report VOIDED to complete pending compensation.
    if (state.equals("FAILED"))
      db.update(
          "UPDATE payment SET status='VOIDED',reason='No charge to refund',updated_at=now() WHERE"
              + " booking_id=?",
          e.bookingId());
    messages.payment(
        PaymentEvent.RESULTS,
        e.result(state.equals("FAILED") ? "VOIDED" : state, "No further refund required"));
  }

  private void insert(PaymentEvent e, String status, String ref, String reason) {
    db.update(
        "INSERT INTO"
            + " payment(booking_id,user_id,amount,currency,provider,status,provider_reference,reason)"
            + " VALUES(?,?,?,?,?,?,?,?)",
        e.bookingId(),
        e.userId(),
        e.amount(),
        e.currency(),
        e.provider(),
        status,
        ref,
        reason);
  }
}
