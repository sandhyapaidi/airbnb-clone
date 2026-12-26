package com.airbnb.shared;

public final class CurrentUser {
  private CurrentUser() {}

  public static Long id() {
    var a =
        org.springframework.security.core.context.SecurityContextHolder.getContext()
            .getAuthentication();
    if (a == null || !(a.getPrincipal() instanceof org.springframework.security.oauth2.jwt.Jwt jwt))
      throw new org.springframework.security.access.AccessDeniedException("JWT required");
    return Long.valueOf(jwt.getSubject());
  }
}
