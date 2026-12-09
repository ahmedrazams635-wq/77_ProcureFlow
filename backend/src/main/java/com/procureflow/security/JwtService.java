package com.procureflow.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey key;
    private final long accessSeconds;

    public JwtService(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.access-minutes}") long minutes) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessSeconds = minutes * 60;
    }

    public String issue(long userId) {
        Instant now = Instant.now();
        return Jwts.builder().subject(Long.toString(userId)).issuer("procureflow")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(accessSeconds))).signWith(key).compact();
    }

    /** Throws JwtException when the signature, issuer or expiry is invalid. */
    public long verify(String token) {
        return Long.parseLong(Jwts.parser().verifyWith(key).requireIssuer("procureflow").build()
                .parseSignedClaims(token).getPayload().getSubject());
    }
}
