package com.airbnb.strategy;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class PaymentStrategyRegistry {
  private final Map<String, PaymentStrategy> strategies;

  public PaymentStrategyRegistry(List<PaymentStrategy> values) {
    Map<String, PaymentStrategy> map = new HashMap<>();
    for (var v : values)
      if (map.put(v.provider(), v) != null) throw new IllegalStateException("Duplicate provider");
    strategies = Map.copyOf(map);
  }

  public PaymentStrategy get(String provider) {
    var s = strategies.get(provider);
    if (s == null) throw new IllegalArgumentException("Unsupported payment provider");
    return s;
  }
}
