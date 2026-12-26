package com.airbnb.booking;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BookingStateTest {
  @Test
  void happyPath() {
    assertEquals("RESERVED", BookingState.next("PENDING", "RESERVED"));
    assertEquals("CONFIRMED", BookingState.next("CONFIRM_PENDING", "CONFIRMED"));
  }

  @Test
  void cancellationWinsOverLateSuccess() {
    for (String e : new String[] {"RESERVED", "CONFIRMED", "EXPIRED", "REJECTED"})
      assertEquals("CANCEL_PENDING", BookingState.next("CANCEL_PENDING", e));
    assertEquals("CANCELLED", BookingState.next("CANCEL_PENDING", "RELEASED"));
  }

  @Test
  void lateResultsCannotResurrectTerminalBooking() {
    for (String s : new String[] {"EXPIRED", "REJECTED", "CANCELLED"})
      for (String e : new String[] {"RESERVED", "CONFIRMED", "EXPIRED"})
        assertEquals(s, BookingState.next(s, e));
  }

  @Test
  void holdMayExpireWhileConfirmationIsInFlight() {
    assertEquals("EXPIRED", BookingState.next("CONFIRM_PENDING", "EXPIRED"));
  }

  @org.junit.jupiter.api.Test
  void failedPaymentCompletesOnlyAfterRelease() {
    assertEquals("PAYMENT_FAILED", BookingState.next("RELEASE_PENDING", "RELEASED"));
  }

  @org.junit.jupiter.api.Test
  void expiryCanInterruptPayment() {
    assertEquals("EXPIRED", BookingState.next("PAYMENT_PENDING", "EXPIRED"));
  }
}
