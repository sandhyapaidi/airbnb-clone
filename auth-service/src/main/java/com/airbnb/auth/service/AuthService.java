package com.airbnb.auth.service;

import com.airbnb.auth.dto.LoginDto;
import com.airbnb.auth.dto.SignUpRequestDto;
import com.airbnb.auth.dto.UserDto;

public interface AuthService {

  UserDto signUp(SignUpRequestDto signUpRequestDto);

  String[] login(LoginDto loginDto);

  String refreshToken(String refreshToken);
}
