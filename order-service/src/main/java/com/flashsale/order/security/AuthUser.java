package com.flashsale.order.security;

/** The logged-in user, built from the JWT token on every request. */
public record AuthUser(Long id, String username, Role role) {
}
