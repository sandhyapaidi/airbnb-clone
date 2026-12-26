package com.airbnb.booking.controller;

import com.airbnb.booking.dto.AddGuestsRequest;
import com.airbnb.booking.dto.BookingResponse;
import com.airbnb.booking.dto.CreateBookingRequest;
import com.airbnb.booking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

  private final BookingService bookingService;

  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  public BookingResponse createBooking(
      @Valid @RequestBody CreateBookingRequest request,
      @RequestHeader("Idempotency-Key") String key,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {

    return bookingService.createBooking(request, Long.valueOf(jwt.getSubject()), key);
  }

  @PostMapping("/{bookingId}/guests")
  public BookingResponse addGuests(
      @PathVariable Long bookingId,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt,
      @Valid @RequestBody AddGuestsRequest request) {

    return bookingService.addGuests(bookingId, Long.valueOf(jwt.getSubject()), request.getGuests());
  }

  @GetMapping("/{bookingId}")
  public BookingResponse getBooking(
      @PathVariable Long bookingId,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {

    return bookingService.getBooking(bookingId, Long.valueOf(jwt.getSubject()));
  }

  @GetMapping("/my")
  public List<BookingResponse> getMyBookings(
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {

    return bookingService.getMyBookings(Long.valueOf(jwt.getSubject()));
  }

  public record PayRequest(@jakarta.validation.constraints.NotBlank String provider) {}

  @PostMapping("/{bookingId}/pay")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public BookingResponse pay(
      @PathVariable Long bookingId,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt,
      @Valid @RequestBody PayRequest request) {
    return bookingService.payBooking(bookingId, Long.valueOf(jwt.getSubject()), request.provider());
  }

  @PostMapping("/{bookingId}/confirm")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public BookingResponse confirm(
      @PathVariable Long bookingId,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {
    return bookingService.confirmBooking(bookingId, Long.valueOf(jwt.getSubject()));
  }

  @PatchMapping("/{bookingId}/cancel")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public BookingResponse cancelBooking(
      @PathVariable Long bookingId,
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {

    return bookingService.cancelBooking(bookingId, Long.valueOf(jwt.getSubject()));
  }
}
