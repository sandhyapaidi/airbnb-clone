package com.airbnb.shared;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import org.junit.jupiter.api.Test;

class StayTest {
  @Test
  void checkoutIsExclusive() {
    var d = LocalDate.now(ZoneOffset.UTC).plusDays(1);
    assertEquals(2, Stay.nights(d, d.plusDays(2), 1).size());
  }

  @Test
  void rejectsInvalidStays() {
    var d = LocalDate.now(ZoneOffset.UTC);
    assertThrows(IllegalArgumentException.class, () -> Stay.nights(d, d, 1));
    assertThrows(IllegalArgumentException.class, () -> Stay.nights(d.minusDays(1), d, 1));
    assertThrows(IllegalArgumentException.class, () -> Stay.nights(d, d.plusDays(1), 0));
  }

  @Test
  void heldAndBookedBothConsumeCapacity() {
    assertTrue(Stay.available(5, 2, 2, 1));
    assertFalse(Stay.available(5, 2, 2, 2));
    assertFalse(Stay.available(1, 1, 0, 1));
  }
}
