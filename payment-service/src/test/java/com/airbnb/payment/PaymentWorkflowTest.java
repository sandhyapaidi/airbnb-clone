package com.airbnb.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;

class PaymentWorkflowTest {
  private JdbcTemplate db;
  private Messages messages;
  private StrategyClient strategy;
  private ObjectMapper json;
  private PaymentWorkflow workflow;

  @BeforeEach
  void setup() {
    db = mock(JdbcTemplate.class);
    messages = mock(Messages.class);
    strategy = mock(StrategyClient.class);
    json = new ObjectMapper().findAndRegisterModules();
    workflow = new PaymentWorkflow(db, messages, strategy, json);
    when(messages.firstPayment(any())).thenReturn(true);
  }

  private PaymentEvent event(String type) {
    return PaymentEvent.command(type, 1L, 2L, new BigDecimal("100.00"), "MOCK_SUCCESS");
  }

  private Map<String, Object> row(String state) {
    return Map.of(
        "user_id",
        2L,
        "amount",
        new BigDecimal("100"),
        "provider",
        "MOCK_SUCCESS",
        "currency",
        "INR",
        "status",
        state,
        "reason",
        "demo");
  }

  @Test
  void duplicateEventDoesNotCallProvider() throws Exception {
    when(messages.firstPayment(any())).thenReturn(false);
    workflow.receive(json.writeValueAsString(event("PAY")));
    verifyNoInteractions(db, strategy);
  }

  @Test
  void replayOfSuccessfulChargeNeverChargesAgain() throws Exception {
    when(db.queryForList(startsWith("SELECT * FROM payment"), any(Object[].class)))
        .thenReturn(List.of(row("SUCCEEDED")));
    workflow.receive(json.writeValueAsString(event("PAY")));
    verifyNoInteractions(strategy);
    verify(messages).payment(eq(PaymentEvent.RESULTS), argThat(e -> e.type().equals("SUCCEEDED")));
  }

  @Test
  void timeoutIsNotReportedAsDecline() throws Exception {
    when(strategy.execute(eq("CHARGE"), any()))
        .thenThrow(new org.springframework.web.client.ResourceAccessException("timeout"));
    assertThrows(
        org.springframework.web.client.ResourceAccessException.class,
        () -> workflow.receive(json.writeValueAsString(event("PAY"))));
    verify(messages, never()).payment(anyString(), any());
  }

  @Test
  void cancelBeforeChargeCreatesVoidTombstone() throws Exception {
    workflow.receive(json.writeValueAsString(event("REFUND")));
    verifyNoInteractions(strategy);
    verify(messages).payment(eq(PaymentEvent.RESULTS), argThat(e -> e.type().equals("VOIDED")));
  }

  @Test
  void refundAfterDeclineDoesNotCallProvider() throws Exception {
    when(db.queryForList(startsWith("SELECT * FROM payment"), any(Object[].class)))
        .thenReturn(List.of(row("FAILED")));
    workflow.receive(json.writeValueAsString(event("REFUND")));
    verifyNoInteractions(strategy);
    verify(messages).payment(eq(PaymentEvent.RESULTS), argThat(e -> e.type().equals("VOIDED")));
  }

  @Test
  void refundReplayDoesNotRefundTwice() throws Exception {
    when(db.queryForList(startsWith("SELECT * FROM payment"), any(Object[].class)))
        .thenReturn(List.of(row("REFUNDED")));
    workflow.receive(json.writeValueAsString(event("REFUND")));
    verifyNoInteractions(strategy);
    verify(messages).payment(eq(PaymentEvent.RESULTS), argThat(e -> e.type().equals("REFUNDED")));
  }

  @Test
  void lateChargeAfterVoidIsSuppressed() throws Exception {
    when(db.queryForList(startsWith("SELECT * FROM payment"), any(Object[].class)))
        .thenReturn(List.of(row("VOIDED")));
    workflow.receive(json.writeValueAsString(event("PAY")));
    verifyNoInteractions(strategy);
    verify(messages).payment(eq(PaymentEvent.RESULTS), argThat(e -> e.type().equals("VOIDED")));
  }
}
