package com.airbnb.strategy;

import com.airbnb.shared.ProviderOperation;
import org.springframework.stereotype.Component;

@Component
public class MockDeclineStrategy implements PaymentStrategy {
  public String provider() {
    return "MOCK_DECLINE";
  }

  public ProviderOperation.Result charge(ProviderOperation r) {
    return new ProviderOperation.Result(r.key(), "FAILED", null, "Simulated provider decline");
  }

  public ProviderOperation.Result refund(ProviderOperation r) {
    throw new IllegalStateException("A declined charge cannot be refunded");
  }
}
