package com.airbnb.strategy;

import com.airbnb.shared.ProviderOperation;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderLedger {
  private final JdbcTemplate db;
  private final PaymentStrategyRegistry strategies;

  public ProviderLedger(JdbcTemplate db, PaymentStrategyRegistry strategies) {
    this.db = db;
    this.strategies = strategies;
  }

  @Transactional
  public ProviderOperation.Result execute(ProviderOperation r) {
    if (!Set.of("CHARGE", "REFUND").contains(r.operation()))
      throw new IllegalArgumentException("Unknown operation");
    // One booking lock serializes charge/refund and their retries across service replicas.
    db.queryForList("SELECT pg_advisory_xact_lock(?)", r.bookingId());
    var rows =
        db.queryForList(
            "SELECT * FROM provider_operation WHERE booking_id=? AND operation=?",
            r.bookingId(),
            r.operation());
    if (!rows.isEmpty()) {
      var old = rows.get(0);
      if (!old.get("operation_key").equals(r.key())
          || !old.get("provider").equals(r.provider())
          || ((BigDecimal) old.get("amount")).compareTo(r.amount()) != 0
          || !old.get("currency").equals(r.currency()))
        throw new IllegalStateException(
            "Operation key or payload conflicts with existing operation");
      return result(old);
    }
    PaymentStrategy strategy = strategies.get(r.provider());
    ProviderOperation.Result result;
    if (r.operation().equals("CHARGE")) result = strategy.charge(r);
    else {
      var charges =
          db.queryForList(
              "SELECT * FROM provider_operation WHERE booking_id=? AND operation='CHARGE'",
              r.bookingId());
      if (charges.isEmpty() || !charges.get(0).get("status").equals("SUCCEEDED"))
        throw new IllegalStateException("No successful charge to refund");
      var c = charges.get(0);
      if (!c.get("provider").equals(r.provider())
          || ((BigDecimal) c.get("amount")).compareTo(r.amount()) != 0
          || !c.get("currency").equals(r.currency()))
        throw new IllegalStateException("Refund must match original full charge");
      result = strategy.refund(r);
    }
    db.update(
        "INSERT INTO"
            + " provider_operation(operation_key,booking_id,operation,provider,amount,currency,status,reference,reason)"
            + " VALUES(?,?,?,?,?,?,?,?,?)",
        r.key(),
        r.bookingId(),
        r.operation(),
        r.provider(),
        r.amount(),
        r.currency(),
        result.status(),
        result.reference(),
        result.reason());
    return result;
  }

  private ProviderOperation.Result result(Map<String, Object> r) {
    return new ProviderOperation.Result(
        (String) r.get("operation_key"),
        (String) r.get("status"),
        (String) r.get("reference"),
        (String) r.get("reason"));
  }
}
