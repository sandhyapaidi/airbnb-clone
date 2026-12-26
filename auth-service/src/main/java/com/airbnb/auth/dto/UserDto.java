package com.airbnb.auth.dto;

import lombok.Data;

@Data
public class UserDto {
  private String name;
  private String email;
  private Long id;
}
