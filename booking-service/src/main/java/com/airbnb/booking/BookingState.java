package com.airbnb.booking;

public final class BookingState {
  private BookingState() {}

  public static String next(String current, String event) {
    return switch (event) {
      case "RESERVED" -> current.equals("PENDING") ? "RESERVED" : current;
      case "REJECTED" -> current.equals("PENDING") ? "REJECTED" : current;
      case "CONFIRMED" -> current.equals("CONFIRM_PENDING") ? "CONFIRMED" : current;
      case "RELEASED" ->
          current.equals("CANCEL_PENDING")
              ? "CANCELLED"
              : current.equals("RELEASE_PENDING") ? "PAYMENT_FAILED" : current;
      case "EXPIRED" ->
          java.util.Set.of(
                      "PENDING", "RESERVED", "GUESTS_ADDED", "PAYMENT_PENDING", "CONFIRM_PENDING")
                  .contains(current)
              ? "EXPIRED"
              : current;
      default -> throw new IllegalArgumentException("Unknown inventory result");
    };
  }
}
