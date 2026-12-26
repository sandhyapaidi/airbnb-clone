package com.airbnb.inventory.exception;

import java.time.LocalDateTime;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ApiError {

  private LocalDateTime timestamp;

  private int status;

  private String error;

  private String message;

  private Map<String, String> validationErrors;
}
