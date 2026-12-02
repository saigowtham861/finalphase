package com.foodapp.user.auth;

import com.foodapp.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

/** OTP generation + verification backed by Redis (TTL, rate limit, attempt limit). */
@Service
public class OtpService {
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final String OTP_KEY = "otp:";
    private static final String RATE_KEY = "otp:rate:";
    private static final String ATTEMPT_KEY = "otp:attempt:";

    private final StringRedisTemplate redis;
    private final boolean devMode;
    private final Duration ttl;
    private final int maxPerWindow;
    private final SecureRandom random = new SecureRandom();

    public OtpService(StringRedisTemplate redis,
                      @Value("${app.otp.dev-mode}") boolean devMode,
                      @Value("${app.otp.ttl-minutes}") long ttlMinutes,
                      @Value("${app.otp.max-requests-per-10min}") int maxPerWindow) {
        this.redis = redis;
        this.devMode = devMode;
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.maxPerWindow = maxPerWindow;
    }

    public void sendOtp(String phone) {
        Long count = redis.opsForValue().increment(RATE_KEY + phone);
        if (count != null && count == 1) {
            redis.expire(RATE_KEY + phone, Duration.ofMinutes(10));
        }
        if (count != null && count > maxPerWindow) {
            throw ApiException.tooMany("Too many OTP requests. Try again later.");
        }
        String otp = devMode ? "123456" : String.format("%06d", random.nextInt(1_000_000));
        redis.opsForValue().set(OTP_KEY + phone, otp, ttl);
        redis.delete(ATTEMPT_KEY + phone);
        // TODO: integrate SMS provider (MSG91 / Twilio). Never log OTP in production.
        log.info("OTP generated for {}{}", phone, devMode ? " (dev mode, OTP=123456)" : "");
    }

    public void verifyOtp(String phone, String otp) {
        String attemptsKey = ATTEMPT_KEY + phone;
        Long attempts = redis.opsForValue().increment(attemptsKey);
        if (attempts != null && attempts == 1) redis.expire(attemptsKey, ttl);
        if (attempts != null && attempts > 5) {
            redis.delete(OTP_KEY + phone);
            throw ApiException.tooMany("Too many wrong attempts. Request a new OTP.");
        }
        String expected = redis.opsForValue().get(OTP_KEY + phone);
        if (expected == null) throw ApiException.badRequest("OTP expired. Request a new one.");
        if (!expected.equals(otp)) throw ApiException.badRequest("Invalid OTP");
        redis.delete(OTP_KEY + phone);
        redis.delete(attemptsKey);
    }
}
