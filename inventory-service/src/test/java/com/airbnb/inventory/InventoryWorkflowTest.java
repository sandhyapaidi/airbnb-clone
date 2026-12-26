package com.airbnb.inventory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;

class InventoryWorkflowTest {
  private JdbcTemplate db;
  private Messages messages;
  private ObjectMapper json;
  private InventoryWorkflow workflow;
  private Event command;

  @BeforeEach
  void setup() {
    db = mock(JdbcTemplate.class);
    messages = mock(Messages.class);
    json = new ObjectMapper().findAndRegisterModules();
    workflow = new InventoryWorkflow(db, messages, json);
    var d = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    command = Event.command("RESERVE", 1L, 2L, 3L, d, d.plusDays(2), 1);
    when(messages.first(any())).thenReturn(true);
  }

  private Map<String, Object> stock(boolean closed, int total, int held, int booked) {
    return Map.of(
        "closed",
        closed,
        "total_count",
        total,
        "reserved_count",
        held,
        "booked_count",
        booked,
        "price",
        new BigDecimal("2500.00"));
  }

  private void setupStock(List<Map<String, Object>> rows) {
    when(db.queryForList(startsWith("SELECT hotel_id FROM room_gate"), any(Object[].class)))
        .thenReturn(List.of(Map.of("hotel_id", 2L)));
    when(db.queryForList(startsWith("SELECT * FROM inventory"), any(Object[].class)))
        .thenReturn(rows);
  }

  @Test
  void duplicateEventHasNoBusinessEffects() throws Exception {
    when(messages.first(any())).thenReturn(false);
    workflow.receive(json.writeValueAsString(command));
    verifyNoInteractions(db);
    verify(messages, never()).send(anyString(), any());
  }

  @Test
  void oneMissingNightRejectsEntireStay() throws Exception {
    setupStock(List.of(stock(false, 2, 0, 0)));
    workflow.receive(json.writeValueAsString(command));
    verify(messages).send(eq(Event.RESULTS), argThat(e -> e.type().equals("REJECTED")));
    verify(db, never())
        .update(startsWith("UPDATE inventory SET reserved_count"), any(Object[].class));
  }

  @Test
  void closedNightRejectsEntireStay() throws Exception {
    setupStock(List.of(stock(false, 2, 0, 0), stock(true, 2, 0, 0)));
    workflow.receive(json.writeValueAsString(command));
    verify(messages).send(eq(Event.RESULTS), argThat(e -> e.type().equals("REJECTED")));
  }

  @Test
  void completeStayUsesInventoryPrice() throws Exception {
    setupStock(List.of(stock(false, 2, 0, 0), stock(false, 2, 0, 0)));
    workflow.receive(json.writeValueAsString(command));
    verify(messages)
        .send(
            eq(Event.RESULTS),
            argThat(
                e ->
                    e.type().equals("RESERVED")
                        && e.amount().compareTo(new BigDecimal("5000")) == 0));
    verify(db).update(startsWith("UPDATE inventory SET reserved_count"), any(Object[].class));
  }
}
