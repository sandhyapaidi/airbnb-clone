package com.airbnb.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GuestRequest {

  @NotBlank private String name;

  @NotNull
  @Min(0)
  private Integer age;

  @NotBlank private String gender;
}
