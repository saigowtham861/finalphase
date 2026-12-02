package com.foodapp.user.security;

import com.foodapp.user.entity.Role;

/** Principal placed in the SecurityContext after JWT validation. */
public record AuthUser(Long id, Role role) {}
