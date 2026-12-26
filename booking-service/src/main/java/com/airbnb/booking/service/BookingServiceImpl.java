package com.airbnb.booking.service;

import com.airbnb.booking.dto.*;
import com.airbnb.booking.entity.*;
import com.airbnb.booking.exception.ResourceNotFoundException;
import com.airbnb.booking.repository.BookingRepository;
import com.airbnb.shared.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
  private final BookingRepository bookingRepository;
  private final Messages messages;
  private final JdbcTemplate db;

  @Transactional
  public BookingResponse createBooking(CreateBookingRequest r, Long userId, String key) {
    Stay.nights(r.getCheckInDate(), r.getCheckoutDate(), r.getRoomsCount());
    if (key == null || key.isBlank() || key.length() > 100)
      throw new IllegalArgumentException("Idempotency-Key must be 1-100 characters");
    // Serialize retries for this user/key before reading/inserting through JPA.
    db.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?,0))", userId + ":" + key);
    var existing = bookingRepository.findByUserIdAndRequestKey(userId, key);
    if (existing.isPresent()) {
      Booking b = existing.get();
      if (!b.getHotelId().equals(r.getHotelId())
          || !b.getRoomId().equals(r.getRoomId())
          || !b.getCheckInDate().equals(r.getCheckInDate())
          || !b.getCheckoutDate().equals(r.getCheckoutDate())
          || !b.getRoomsCount().equals(r.getRoomsCount()))
        throw new IllegalStateException("Idempotency-Key reused with another body");
      return toResponse(b);
    }
    Booking b = new Booking();
    b.setUserId(userId);
    b.setHotelId(r.getHotelId());
    b.setRoomId(r.getRoomId());
    b.setCheckInDate(r.getCheckInDate());
    b.setCheckoutDate(r.getCheckoutDate());
    b.setRoomsCount(r.getRoomsCount());
    b.setRequestKey(key);
    b.setBookingStatus(BookingStatus.PENDING);
    bookingRepository.saveAndFlush(b);
    messages.send(Event.COMMANDS, command("RESERVE", b));
    return toResponse(b);
  }

  @Transactional
  public BookingResponse addGuests(Long id, Long userId, List<GuestRequest> requests) {
    Booking b = owned(id, userId, true);
    if (!Set.of(BookingStatus.RESERVED, BookingStatus.GUESTS_ADDED).contains(b.getBookingStatus()))
      throw new IllegalStateException("Wait for RESERVED before adding guests");
    b.getGuests().clear();
    for (var r : requests) {
      Guest g = new Guest();
      g.setBooking(b);
      g.setName(r.getName());
      g.setAge(r.getAge());
      g.setGender(r.getGender());
      b.getGuests().add(g);
    }
    b.setBookingStatus(BookingStatus.GUESTS_ADDED);
    bookingRepository.saveAndFlush(b);
    return toResponse(b);
  }

  @Transactional(readOnly = true)
  public BookingResponse getBooking(Long id, Long userId) {
    return toResponse(owned(id, userId, false));
  }

  @Transactional(readOnly = true)
  public List<BookingResponse> getMyBookings(Long userId) {
    return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public BookingResponse confirmBooking(Long id, Long userId) {
    owned(id, userId, true);
    throw new IllegalStateException(
        "Use POST /bookings/{id}/pay; confirmation follows verified payment result");
  }

  @Transactional
  public BookingResponse payBooking(Long id, Long userId, String provider) {
    if (!Set.of("MOCK_SUCCESS", "MOCK_DECLINE").contains(provider))
      throw new IllegalArgumentException("Use MOCK_SUCCESS or MOCK_DECLINE");
    Booking b = owned(id, userId, true);
    if (!"NOT_STARTED".equals(b.getPaymentStatus())) {
      if (!provider.equals(b.getPaymentProvider()))
        throw new IllegalStateException("Provider already chosen for this booking");
      return toResponse(b);
    }
    if (!Set.of(BookingStatus.RESERVED, BookingStatus.GUESTS_ADDED).contains(b.getBookingStatus()))
      throw new IllegalStateException("Wait until booking is RESERVED before paying");
    if (b.getAmount() == null || b.getAmount().signum() <= 0)
      throw new IllegalStateException("Authoritative inventory price is missing");
    b.setPaymentProvider(provider);
    b.setPaymentStatus("PENDING");
    b.setBookingStatus(BookingStatus.PAYMENT_PENDING);
    messages.payment(
        PaymentEvent.COMMANDS,
        PaymentEvent.command("PAY", b.getId(), b.getUserId(), b.getAmount(), provider));
    return toResponse(b);
  }

  @Transactional
  public BookingResponse cancelBooking(Long id, Long userId) {
    Booking b = owned(id, userId, true);
    if (Set.of(
            BookingStatus.CANCEL_PENDING,
            BookingStatus.CANCELLED,
            BookingStatus.REJECTED,
            BookingStatus.EXPIRED,
            BookingStatus.PAYMENT_FAILED)
        .contains(b.getBookingStatus())) return toResponse(b);
    b.setBookingStatus(BookingStatus.CANCEL_PENDING);
    PaymentCompensation.refundIfNeeded(b, messages);
    messages.send(Event.COMMANDS, command("RELEASE", b));
    return toResponse(b);
  }

  private Booking owned(Long id, Long userId, boolean lock) {
    Booking b =
        (lock ? bookingRepository.lockById(id) : bookingRepository.findById(id))
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    if (!b.getUserId().equals(userId))
      throw new org.springframework.security.access.AccessDeniedException(
          "This booking belongs to another user");
    return b;
  }

  private Event command(String type, Booking b) {
    return Event.command(
        type,
        b.getId(),
        b.getHotelId(),
        b.getRoomId(),
        b.getCheckInDate(),
        b.getCheckoutDate(),
        b.getRoomsCount());
  }

  private BookingResponse toResponse(Booking booking) {

    BookingResponse response = new BookingResponse();
    response.setPaymentStatus(booking.getPaymentStatus());
    response.setPaymentProvider(booking.getPaymentProvider());
    response.setFailureReason(booking.getFailureReason());
    response.setId(booking.getId());
    response.setHotelId(booking.getHotelId());
    response.setRoomId(booking.getRoomId());
    response.setUserId(booking.getUserId());
    response.setCheckInDate(booking.getCheckInDate());
    response.setCheckoutDate(booking.getCheckoutDate());
    response.setRoomsCount(booking.getRoomsCount());
    response.setAmount(booking.getAmount());
    response.setBookingStatus(booking.getBookingStatus());
    response.setCreatedAt(booking.getCreatedAt());
    response.setUpdatedAt(booking.getUpdatedAt());

    response.setGuests(
        booking.getGuests().stream()
            .map(
                guest -> {
                  BookingResponse.GuestResponse guestResponse = new BookingResponse.GuestResponse();
                  guestResponse.setId(guest.getId());
                  guestResponse.setName(guest.getName());
                  guestResponse.setAge(guest.getAge());
                  guestResponse.setGender(guest.getGender());
                  return guestResponse;
                })
            .toList());

    return response;
  }
}
