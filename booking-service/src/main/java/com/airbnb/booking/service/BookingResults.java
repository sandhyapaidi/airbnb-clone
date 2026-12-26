package com.airbnb.booking.service;

import com.airbnb.booking.BookingState;
import com.airbnb.booking.entity.BookingStatus;
import com.airbnb.booking.repository.BookingRepository;
import com.airbnb.shared.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingResults {
  private final BookingRepository bookings;
  private final Messages messages;
  private final ObjectMapper json;

  @KafkaListener(topics = Event.RESULTS)
  @Transactional
  public void receive(String payload) throws Exception {
    Event e = json.readValue(payload, Event.class);
    if (!messages.first(e)) return;
    var b =
        bookings
            .lockById(e.bookingId())
            .orElseThrow(() -> new IllegalStateException("Unknown booking"));
    String old = b.getBookingStatus().name(), next = BookingState.next(old, e.type());
    if (!old.equals(next)) {
      b.setBookingStatus(BookingStatus.valueOf(next));
      if (e.amount() != null) b.setAmount(e.amount());
      if (e.reason() != null) b.setFailureReason(e.reason());
      if (next.equals("EXPIRED")) PaymentCompensation.refundIfNeeded(b, messages);
    }
  }
}
