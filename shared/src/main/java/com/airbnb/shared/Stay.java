package com.airbnb.shared;

import java.time.*;
import java.util.*;

public final class Stay {
  private Stay() {}

  public static List<LocalDate> nights(LocalDate start, LocalDate end, int count) {
    if (start == null
        || end == null
        || !end.isAfter(start)
        || start.isBefore(LocalDate.now(ZoneOffset.UTC))
        || count < 1
        || count > 100
        || end.toEpochDay() - start.toEpochDay() > 365)
      throw new IllegalArgumentException("Use a future stay of 1-365 nights and 1-100 rooms");
    return start.datesUntil(end).toList();
  }

  public static boolean available(int total, int held, int booked, int requested) {
    return requested > 0 && total - held - booked >= requested;
  }
}
