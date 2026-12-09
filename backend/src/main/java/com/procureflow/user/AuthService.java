package com.procureflow.user;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.procureflow.common.ApiException;
import com.procureflow.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(noRollbackFor = ApiException.class) // token revocation must survive the rejection
public class AuthService {
    private static final int MAX_FAILURES = 5;
    private final UserRepository users;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Duration refreshTtl;
    private final SecureRandom random = new SecureRandom();
    private final Cache<String, Integer> failures = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(15)).maximumSize(10_000).build();
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository tokens, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.jwt.refresh-days}") long refreshDays) {
        this.users = users;
        this.tokens = tokens;
        this.encoder = encoder;
        this.jwt = jwt;
        this.refreshTtl = Duration.ofDays(refreshDays);
        this.dummyHash = encoder.encode("timing-equaliser");
    }

    public record Session(String accessToken, String refreshToken, Duration ttl, UserDtos.UserView user) {}

    public Session login(String email, String password) {
        String key = email.trim().toLowerCase(Locale.ROOT);
        if (failures.asMap().getOrDefault(key, 0) >= MAX_FAILURES)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed attempts. Try again later.");
        User user = users.findByEmail(key).orElse(null);
        boolean ok = encoder.matches(password, user == null ? dummyHash : user.getPasswordHash());
        if (!ok || user == null || !user.isActive()) {
            failures.asMap().merge(key, 1, Integer::sum);
            throw ApiException.unauthorized("Invalid email or password");
        }
        failures.invalidate(key);
        return open(user);
    }

    /** Refresh tokens are single use. Replaying a used one revokes every session of that user. */
    public Session refresh(String raw) {
        if (raw == null) throw ApiException.unauthorized("Session expired");
        RefreshToken token = tokens.lockByHash(hash(raw)).orElseThrow(() -> ApiException.unauthorized("Session expired"));
        if (token.isRevoked()) {
            tokens.revokeAll(token.getUserId());
            throw ApiException.unauthorized("Session expired");
        }
        User user = users.findById(token.getUserId()).filter(User::isActive).orElse(null);
        if (user == null || token.getExpiresAt().isBefore(Instant.now())) throw ApiException.unauthorized("Session expired");
        token.setRevoked(true);
        return open(user);
    }

    public void logout(String raw) {
        if (raw != null) tokens.lockByHash(hash(raw)).ifPresent(t -> t.setRevoked(true));
    }

    @Scheduled(cron = "0 15 3 * * *")
    public void purgeExpired() { tokens.deleteExpired(Instant.now()); }

    private Session open(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken t = new RefreshToken();
        t.setUserId(user.getId());
        t.setTokenHash(hash(raw));
        t.setExpiresAt(Instant.now().plus(refreshTtl));
        tokens.save(t);
        return new Session(jwt.issue(user.getId()), raw, refreshTtl, UserDtos.UserView.of(user));
    }

    static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
