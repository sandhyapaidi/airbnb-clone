package com.airbnb.strategy;

import com.airbnb.shared.ProviderOperation;

public interface PaymentStrategy {
  String provider();

  ProviderOperation.Result charge(ProviderOperation request);

  ProviderOperation.Result refund(ProviderOperation request);
}
