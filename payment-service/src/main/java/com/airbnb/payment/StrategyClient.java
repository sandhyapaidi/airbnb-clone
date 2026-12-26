package com.airbnb.payment;

import com.airbnb.shared.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StrategyClient {
  private final RestClient client;

  public StrategyClient(
      @Value("${app.strategy-url}") String url, @Value("${app.service-token}") String token) {
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3000);
    factory.setReadTimeout(5000);
    client =
        RestClient.builder()
            .baseUrl(url)
            .requestFactory(factory)
            .defaultHeader("X-Service-Token", token)
            .build();
  }

  public ProviderOperation.Result execute(String operation, PaymentEvent e) {
    String key = "booking-" + e.bookingId() + "-" + operation.toLowerCase(java.util.Locale.ROOT);
    var result =
        client
            .post()
            .uri("/internal/operations")
            .body(
                new ProviderOperation(
                    key, e.bookingId(), operation, e.provider(), e.amount(), e.currency()))
            .retrieve()
            .body(ProviderOperation.Result.class);
    if (result == null
        || !key.equals(result.key())
        || !(operation.equals("CHARGE")
                ? java.util.Set.of("SUCCEEDED", "FAILED")
                : java.util.Set.of("REFUNDED"))
            .contains(result.status()))
      throw new IllegalStateException("Invalid provider response; retry/reconcile");
    return result;
  }
}
