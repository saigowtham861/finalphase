package com.foodapp.user.auth;

import com.foodapp.common.ApiException;
import com.foodapp.user.dto.AuthDtos.*;
import com.foodapp.user.entity.Role;
import com.foodapp.user.entity.User;
import com.foodapp.user.repo.UserRepository;
import com.foodapp.user.security.AuthUser;
import com.foodapp.user.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {
    private static final Set<Role> SELF_REGISTER_ROLES = Set.of(Role.CUSTOMER, Role.RESTAURANT, Role.PARTNER);

    private final OtpService otpService;
    private final UserRepository users;
    private final JwtService jwt;

    public AuthService(OtpService otpService, UserRepository users, JwtService jwt) {
        this.otpService = otpService;
        this.users = users;
        this.jwt = jwt;
    }

    public void requestOtp(String phone) { otpService.sendOtp(phone); }

    @Transactional
    public TokenResponse verifyOtp(OtpVerifyRequest req) {
        otpService.verifyOtp(req.phone(), req.otp());
        User user = users.findByPhone(req.phone()).orElseGet(() -> register(req));
        if (!user.isActive()) throw ApiException.unauthorized("Account is disabled");
        return tokens(user);
    }

    public TokenResponse refresh(String refreshToken) {
        AuthUser au = jwt.parse(refreshToken, JwtService.REFRESH);
        User user = users.findById(au.id()).orElseThrow(() -> ApiException.unauthorized("User not found"));
        if (!user.isActive()) throw ApiException.unauthorized("Account is disabled");
        return tokens(user);
    }

    private User register(OtpVerifyRequest req) {
        Role role = req.role() == null ? Role.CUSTOMER : req.role();
        if (!SELF_REGISTER_ROLES.contains(role)) throw ApiException.badRequest("Role not allowed for self registration");
        User u = new User();
        u.setPhone(req.phone());
        u.setName(req.name() == null || req.name().isBlank() ? "User" + req.phone().substring(6) : req.name().trim());
        u.setRole(role);
        return users.save(u);
    }

    private TokenResponse tokens(User u) {
        return new TokenResponse(jwt.generateAccessToken(u), jwt.generateRefreshToken(u),
                jwt.accessTtlSeconds(), new UserDto(u.getId(), u.getName(), u.getPhone(), u.getEmail(), u.getRole()));
    }
}
