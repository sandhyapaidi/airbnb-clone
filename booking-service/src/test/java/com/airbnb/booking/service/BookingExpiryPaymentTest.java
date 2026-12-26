package com.airbnb.booking.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.airbnb.booking.entity.*;
import com.airbnb.booking.repository.BookingRepository;
import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;

class BookingExpiryPaymentTest {
  @Test
  void successfulChargeIsRefundedIfInventoryRefusesExpiredHold() throws Exception {
    var repo = mock(BookingRepository.class);
    var messages = mock(Messages.class);
    var json = new ObjectMapper().findAndRegisterModules();
    var b = new Booking();
    b.setId(1L);
    b.setUserId(2L);
    b.setPaymentProvider("MOCK_SUCCESS");
    b.setAmount(new BigDecimal("100"));
    b.setPaymentStatus("SUCCEEDED");
    b.setBookingStatus(BookingStatus.CONFIRM_PENDING);
    when(repo.lockById(1L)).thenReturn(Optional.of(b));
    when(messages.first(any())).thenReturn(true);
    Event event =
        Event.command("CONFIRM", 1L, 3L, 4L, null, null, 1).result("EXPIRED", null, "Hold expired");
    new BookingResults(repo, messages, json).receive(json.writeValueAsString(event));
    assertEquals(BookingStatus.EXPIRED, b.getBookingStatus());
    assertEquals("REFUND_PENDING", b.getPaymentStatus());
    verify(messages)
        .payment(
            eq(PaymentEvent.COMMANDS),
            argThat(
                e ->
                    e.type().equals("REFUND") && e.amount().compareTo(new BigDecimal("100")) == 0));
  }

  @Test
  void unpaidExpiryDoesNotFabricateRefund() throws Exception {
    var repo = mock(BookingRepository.class);
    var messages = mock(Messages.class);
    var json = new ObjectMapper().findAndRegisterModules();
    var b = new Booking();
    b.setId(1L);
    b.setBookingStatus(BookingStatus.RESERVED);
    when(repo.lockById(1L)).thenReturn(Optional.of(b));
    when(messages.first(any())).thenReturn(true);
    new BookingResults(repo, messages, json)
        .receive(
            json.writeValueAsString(
                Event.command("RESERVE", 1L, 3L, 4L, null, null, 1)
                    .result("EXPIRED", null, "Expired")));
    assertEquals(BookingStatus.EXPIRED, b.getBookingStatus());
    assertEquals("NOT_STARTED", b.getPaymentStatus());
    verify(messages, never()).payment(anyString(), any());
  }
}
