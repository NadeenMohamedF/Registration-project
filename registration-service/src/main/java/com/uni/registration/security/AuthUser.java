package com.uni.registration.security;

/** The authenticated caller, taken from the JWT. */
public record AuthUser(Long userId, String email, String role) {
    public boolean isAdmin() { return "ADMIN".equals(role); }
    public boolean isStudent() { return "STUDENT".equals(role); }
    public boolean isService() { return "SERVICE".equals(role); }
}
