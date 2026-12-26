package com.airbnb.strategy;

import static org.junit.jupiter.api.Assertions.*;

import com.airbnb.shared.ProviderOperation;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;

class PaymentStrategyTest {
  private ProviderOperation request(String operation, String provider) {
    return new ProviderOperation("test", 1L, operation, provider, new BigDecimal("100.00"), "INR");
  }

  @Test
  void choosesRegisteredProvider() {
    var s = new MockSuccessStrategy();
    assertSame(
        s, new PaymentStrategyRegistry(List.of(s, new MockDeclineStrategy())).get("MOCK_SUCCESS"));
  }

  @Test
  void unknownProviderIsRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new PaymentStrategyRegistry(List.of(new MockSuccessStrategy())).get("UNKNOWN"));
  }

  @Test
  void chargeAndRefundHaveDistinctResults() {
    var s = new MockSuccessStrategy();
    assertEquals("SUCCEEDED", s.charge(request("CHARGE", s.provider())).status());
    assertEquals("REFUNDED", s.refund(request("REFUND", s.provider())).status());
  }

  @Test
  void declinedChargeCannotBeRefunded() {
    var s = new MockDeclineStrategy();
    assertEquals("FAILED", s.charge(request("CHARGE", s.provider())).status());
    assertThrows(IllegalStateException.class, () -> s.refund(request("REFUND", s.provider())));
  }
}
