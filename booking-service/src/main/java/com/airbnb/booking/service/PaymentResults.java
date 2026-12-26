package com.airbnb.booking.service;

import com.airbnb.booking.entity.*;
import com.airbnb.booking.repository.BookingRepository;
import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentResults {
  private final BookingRepository bookings;
  private final Messages messages;
  private final ObjectMapper json;

  public PaymentResults(BookingRepository bookings, Messages messages, ObjectMapper json) {
    this.bookings = bookings;
    this.messages = messages;
    this.json = json;
  }

  @KafkaListener(topics = PaymentEvent.RESULTS)
  @Transactional
  public void receive(String payload) throws Exception {
    PaymentEvent e = json.readValue(payload, PaymentEvent.class);
    if (!java.util.Set.of("SUCCEEDED", "FAILED", "REFUNDED", "VOIDED").contains(e.type()))
      throw new IllegalArgumentException("Unknown payment result");
    if (!messages.firstPayment(e)) return;
    Booking b =
        bookings
            .lockById(e.bookingId())
            .orElseThrow(() -> new IllegalStateException("Unknown booking"));
    if (!b.getUserId().equals(e.userId())
        || b.getAmount() == null
        || b.getAmount().compareTo(e.amount()) != 0
        || !java.util.Objects.equals(b.getPaymentProvider(), e.provider()))
      throw new IllegalStateException("Payment result does not match booking");
    if (e.type().equals("SUCCEEDED")) {
      if (java.util.Set.of("REFUNDED", "VOIDED").contains(b.getPaymentStatus())) return;
      if (b.getBookingStatus() == BookingStatus.PAYMENT_PENDING) {
        b.setPaymentStatus("SUCCEEDED");
        b.setBookingStatus(BookingStatus.CONFIRM_PENDING);
        messages.send(Event.COMMANDS, inventory("CONFIRM", b));
      } else if (b.getBookingStatus() != BookingStatus.CONFIRM_PENDING
          && b.getBookingStatus() != BookingStatus.CONFIRMED) {
        b.setPaymentStatus("SUCCEEDED");
        PaymentCompensation.refundIfNeeded(b, messages);
      }
    } else if (e.type().equals("FAILED")) {
      if (!java.util.Set.of("REFUNDED", "VOIDED").contains(b.getPaymentStatus()))
        b.setPaymentStatus("FAILED");
      if (b.getBookingStatus() == BookingStatus.PAYMENT_PENDING) {
        b.setFailureReason(e.reason());
        b.setBookingStatus(BookingStatus.RELEASE_PENDING);
        messages.send(Event.COMMANDS, inventory("RELEASE", b));
      }
    } else {
      b.setPaymentStatus(e.type());
    }
  }

  private Event inventory(String type, Booking b) {
    return Event.command(
        type,
        b.getId(),
        b.getHotelId(),
        b.getRoomId(),
        b.getCheckInDate(),
        b.getCheckoutDate(),
        b.getRoomsCount());
  }
}
