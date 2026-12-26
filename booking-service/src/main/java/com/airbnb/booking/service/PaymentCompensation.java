package com.airbnb.booking.service;

import com.airbnb.booking.entity.Booking;
import com.airbnb.shared.*;

public final class PaymentCompensation {
  private PaymentCompensation() {}

  public static void refundIfNeeded(Booking b, Messages messages) {
    if (!java.util.Set.of("PENDING", "SUCCEEDED", "REFUND_PENDING").contains(b.getPaymentStatus()))
      return;
    b.setPaymentStatus("REFUND_PENDING");
    messages.payment(
        PaymentEvent.COMMANDS,
        PaymentEvent.command(
            "REFUND", b.getId(), b.getUserId(), b.getAmount(), b.getPaymentProvider()));
  }
}
