package com.airbnb.shared;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProviderOperation(
    @NotBlank @Size(max = 100) String key,
    @Positive long bookingId,
    @NotBlank String operation,
    @NotBlank String provider,
    @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
    @Pattern(regexp = "INR") @NotNull String currency) {
  public record Result(String key, String status, String reference, String reason) {}
}
