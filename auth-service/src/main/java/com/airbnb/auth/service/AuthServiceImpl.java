package com.airbnb.auth.service;

import com.airbnb.auth.dto.LoginDto;
import com.airbnb.auth.dto.SignUpRequestDto;
import com.airbnb.auth.dto.UserDto;
import com.airbnb.auth.entity.Role;
import com.airbnb.auth.entity.User;
import com.airbnb.auth.exception.ResourceNotFoundException;
import com.airbnb.auth.repository.UserRepository;
import com.airbnb.auth.security.JwtService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

  private final UserRepository userRepository;

  private final ModelMapper modelMapper;

  private final PasswordEncoder passwordEncoder;

  private final AuthenticationManager authenticationManager;

  private final JwtService jwtService;

  @Override
  public UserDto signUp(SignUpRequestDto signUpRequestDto) {

    User existingUser = userRepository.findByEmail(signUpRequestDto.getEmail()).orElse(null);

    if (existingUser != null) {
      throw new RuntimeException("User is already present with same email id");
    }

    User newUser = modelMapper.map(signUpRequestDto, User.class);

    newUser.setRoles(Set.of(Role.GUEST));

    newUser.setPassword(passwordEncoder.encode(signUpRequestDto.getPassword()));

    newUser = userRepository.save(newUser);

    return modelMapper.map(newUser, UserDto.class);
  }

  @Override
  public String[] login(LoginDto loginDto) {

    Authentication authentication =
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(loginDto.getEmail(), loginDto.getPassword()));

    User user = (User) authentication.getPrincipal();

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = jwtService.generateRefreshToken(user);

    return new String[] {accessToken, refreshToken};
  }

  @Override
  public String refreshToken(String refreshToken) {

    Long userId = jwtService.getUserIdFromRefreshToken(refreshToken);

    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

    return jwtService.generateAccessToken(user);
  }
}
