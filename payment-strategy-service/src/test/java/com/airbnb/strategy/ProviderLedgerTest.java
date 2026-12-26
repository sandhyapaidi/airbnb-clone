package com.airbnb.strategy;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.airbnb.shared.ProviderOperation;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;

class ProviderLedgerTest {
  private JdbcTemplate db;
  private PaymentStrategy strategy;
  private ProviderLedger ledger;

  @BeforeEach
  void setup() {
    db = mock(JdbcTemplate.class);
    strategy = mock(PaymentStrategy.class);
    when(strategy.provider()).thenReturn("MOCK_SUCCESS");
    ledger = new ProviderLedger(db, new PaymentStrategyRegistry(List.of(strategy)));
  }

  private ProviderOperation charge(BigDecimal amount) {
    return new ProviderOperation("booking-1-charge", 1, "CHARGE", "MOCK_SUCCESS", amount, "INR");
  }

  @Test
  void persistedChargeReplayDoesNotCallProvider() {
    var row = new HashMap<String, Object>();
    row.put("operation_key", "booking-1-charge");
    row.put("provider", "MOCK_SUCCESS");
    row.put("amount", new BigDecimal("100"));
    row.put("currency", "INR");
    row.put("status", "SUCCEEDED");
    row.put("reference", "ref");
    when(db.queryForList(startsWith("SELECT * FROM provider_operation"), any(Object[].class)))
        .thenReturn(List.of(row));
    assertEquals("SUCCEEDED", ledger.execute(charge(new BigDecimal("100.00"))).status());
    verify(strategy, never()).charge(any());
  }

  @Test
  void idempotencyKeyCannotHideAnAmountChange() {
    when(db.queryForList(startsWith("SELECT * FROM provider_operation"), any(Object[].class)))
        .thenReturn(
            List.of(
                Map.of(
                    "operation_key",
                    "booking-1-charge",
                    "provider",
                    "MOCK_SUCCESS",
                    "amount",
                    new BigDecimal("100"),
                    "currency",
                    "INR")));
    assertThrows(IllegalStateException.class, () -> ledger.execute(charge(new BigDecimal("200"))));
    verify(strategy, never()).charge(any());
  }

  @Test
  void refundRequiresASuccessfulCharge() {
    assertThrows(
        IllegalStateException.class,
        () ->
            ledger.execute(
                new ProviderOperation(
                    "booking-1-refund",
                    1,
                    "REFUND",
                    "MOCK_SUCCESS",
                    new BigDecimal("100"),
                    "INR")));
    verify(strategy, never()).refund(any());
  }
}
