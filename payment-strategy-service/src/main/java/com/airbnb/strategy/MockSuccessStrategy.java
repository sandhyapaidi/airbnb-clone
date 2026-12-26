package com.airbnb.strategy;

import com.airbnb.shared.ProviderOperation;
import org.springframework.stereotype.Component;

@Component
public class MockSuccessStrategy implements PaymentStrategy {
  public String provider() {
    return "MOCK_SUCCESS";
  }

  public ProviderOperation.Result charge(ProviderOperation r) {
    return new ProviderOperation.Result(
        r.key(), "SUCCEEDED", "mock-charge-" + r.bookingId(), "Simulated charge; no money moved");
  }

  public ProviderOperation.Result refund(ProviderOperation r) {
    return new ProviderOperation.Result(
        r.key(),
        "REFUNDED",
        "mock-refund-" + r.bookingId(),
        "Simulated full refund; no money moved");
  }
}
