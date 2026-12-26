package com.airbnb.strategy;

import com.airbnb.shared.ProviderOperation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class ProviderController {
  private final ProviderLedger ledger;

  public ProviderController(ProviderLedger ledger) {
    this.ledger = ledger;
  }

  @PostMapping("/internal/operations")
  public ProviderOperation.Result execute(@Valid @RequestBody ProviderOperation r) {
    return ledger.execute(r);
  }
}
