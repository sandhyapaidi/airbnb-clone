package com.airbnb.auth.dto;

import lombok.Data;

@Data
public class SignUpRequestDto {

  @jakarta.validation.constraints.Email @jakarta.validation.constraints.NotBlank
  private String email;

  @jakarta.validation.constraints.NotNull
  @jakarta.validation.constraints.Size(min = 10, max = 72)
  private String password;

  private String name;
}
