package com.airbnb.booking.service;

import com.airbnb.booking.dto.BookingResponse;
import com.airbnb.booking.dto.CreateBookingRequest;
import com.airbnb.booking.dto.GuestRequest;
import java.util.List;

public interface BookingService {
  BookingResponse payBooking(Long id, Long userId, String provider);

  BookingResponse confirmBooking(Long bookingId, Long userId);

  BookingResponse createBooking(CreateBookingRequest request, Long userId, String key);

  BookingResponse addGuests(Long bookingId, Long userId, List<GuestRequest> guests);

  BookingResponse getBooking(Long bookingId, Long userId);

  List<BookingResponse> getMyBookings(Long userId);

  BookingResponse cancelBooking(Long bookingId, Long userId);
}
