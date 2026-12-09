package com.procureflow.user;

import com.procureflow.common.ApiException;
import com.procureflow.domain.Actor;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private static final String COOKIE = "refresh_token";
    private final AuthService auth;
    private final UserRepository users;
    @Value("${app.cookie-secure}")
    private boolean secureCookie;

    @PostMapping("/login")
    ResponseEntity<UserDtos.AuthResponse> login(@Valid @RequestBody UserDtos.LoginRequest body) {
        return respond(auth.login(body.email(), body.password()));
    }

    @PostMapping("/refresh")
    ResponseEntity<UserDtos.AuthResponse> refresh(@CookieValue(name = COOKIE, required = false) String token,
                                                  @RequestHeader("X-Requested-With") String marker) {
        return respond(auth.refresh(token));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String token,
                                @RequestHeader("X-Requested-With") String marker) {
        auth.logout(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @GetMapping("/me")
    UserDtos.UserView me(@AuthenticationPrincipal Actor actor) {
        return users.findById(actor.userId()).map(UserDtos.UserView::of).orElseThrow(() -> ApiException.notFound("User"));
    }

    private ResponseEntity<UserDtos.AuthResponse> respond(AuthService.Session s) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(s.refreshToken(), s.ttl()))
                .body(new UserDtos.AuthResponse(s.accessToken(), s.user()));
    }

    private String cookie(String value, Duration ttl) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(secureCookie).sameSite("Strict")
                .path("/api/v1/auth").maxAge(ttl).build().toString();
    }
}
