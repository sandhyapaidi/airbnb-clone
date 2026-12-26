package com.airbnb.booking.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.airbnb.booking.entity.*;
import com.airbnb.booking.repository.BookingRepository;
import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;

class PaymentResultsTest {
  private BookingRepository repo;
  private Messages messages;
  private ObjectMapper json;
  private PaymentResults workflow;
  private Booking b;

  @BeforeEach
  void setup() {
    repo = mock(BookingRepository.class);
    messages = mock(Messages.class);
    json = new ObjectMapper().findAndRegisterModules();
    workflow = new PaymentResults(repo, messages, json);
    b = new Booking();
    b.setId(1L);
    b.setUserId(2L);
    b.setHotelId(3L);
    b.setRoomId(4L);
    b.setCheckInDate(LocalDate.now().plusDays(1));
    b.setCheckoutDate(LocalDate.now().plusDays(2));
    b.setRoomsCount(1);
    b.setAmount(new BigDecimal("100"));
    b.setPaymentProvider("MOCK_SUCCESS");
    b.setPaymentStatus("PENDING");
    b.setBookingStatus(BookingStatus.PAYMENT_PENDING);
    when(repo.lockById(1L)).thenReturn(Optional.of(b));
    when(messages.firstPayment(any())).thenReturn(true);
  }

  private String result(String type) throws Exception {
    return json.writeValueAsString(
        PaymentEvent.command("PAY", 1L, 2L, new BigDecimal("100"), "MOCK_SUCCESS")
            .result(type, "test"));
  }

  @Test
  void paymentSuccessRequestsInventoryConfirmation() throws Exception {
    workflow.receive(result("SUCCEEDED"));
    assertEquals(BookingStatus.CONFIRM_PENDING, b.getBookingStatus());
    assertEquals("SUCCEEDED", b.getPaymentStatus());
    verify(messages).send(eq(Event.COMMANDS), argThat(e -> e.type().equals("CONFIRM")));
  }

  @Test
  void lateSuccessAfterExpiryTriggersRefundInsteadOfConfirmation() throws Exception {
    b.setBookingStatus(BookingStatus.EXPIRED);
    workflow.receive(result("SUCCEEDED"));
    assertEquals(BookingStatus.EXPIRED, b.getBookingStatus());
    assertEquals("REFUND_PENDING", b.getPaymentStatus());
    verify(messages).payment(eq(PaymentEvent.COMMANDS), argThat(e -> e.type().equals("REFUND")));
    verify(messages, never()).send(anyString(), any());
  }

  @Test
  void lateSuccessDuringCancellationTriggersRefund() throws Exception {
    b.setBookingStatus(BookingStatus.CANCEL_PENDING);
    workflow.receive(result("SUCCEEDED"));
    assertEquals(BookingStatus.CANCEL_PENDING, b.getBookingStatus());
    verify(messages).payment(eq(PaymentEvent.COMMANDS), argThat(e -> e.type().equals("REFUND")));
  }

  @Test
  void declineReleasesInventory() throws Exception {
    workflow.receive(result("FAILED"));
    assertEquals(BookingStatus.RELEASE_PENDING, b.getBookingStatus());
    assertEquals("FAILED", b.getPaymentStatus());
    verify(messages).send(eq(Event.COMMANDS), argThat(e -> e.type().equals("RELEASE")));
  }

  @Test
  void refundedBookingCannotBeChargedByLateSuccessEvent() throws Exception {
    b.setBookingStatus(BookingStatus.CANCELLED);
    b.setPaymentStatus("REFUNDED");
    workflow.receive(result("SUCCEEDED"));
    assertEquals("REFUNDED", b.getPaymentStatus());
    verify(messages, never()).send(anyString(), any());
    verify(messages, never()).payment(anyString(), any());
  }
}
