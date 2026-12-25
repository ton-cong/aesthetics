package com.example.aesthetics.auth;

import com.example.aesthetics.account.AccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AccountRepository accounts; private final PasswordEncoder encoder; private final JwtService jwt; private final boolean cookieSecure;
    public AuthController(AccountRepository accounts, PasswordEncoder encoder, JwtService jwt,
                          @Value("${app.security.cookie-secure:true}") boolean cookieSecure) {
        this.accounts = accounts; this.encoder = encoder; this.jwt = jwt; this.cookieSecure = cookieSecure;
    }
    record LoginRequest(@NotBlank String username, @NotBlank String password) { }
    record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword, @NotBlank String confirmPassword) { }
    record LoginResponse(String token, String tokenType) { }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return accounts.findByUsername(request.username()).filter(a -> encoder.matches(request.password(), a.getPassword()))
                .<ResponseEntity<?>>map(a -> {
                    String token = jwt.createToken(a.getUsername());
                    setAuthCookie(response, token, Duration.ofMillis(jwt.expirationMillis()));
                    return ResponseEntity.ok(new LoginResponse(token, "Bearer"));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials"));
    }

    @PostMapping("/logout") ResponseEntity<Void> logout(HttpServletResponse response) {
        setAuthCookie(response, "", Duration.ZERO);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/change-password")
    ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication, HttpServletResponse response) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Mật khẩu xác nhận không khớp."));
        }
        if (request.newPassword().length() < 6) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Mật khẩu mới phải có ít nhất 6 ký tự."));
        }
        return accounts.findByUsername(authentication.getName()).map(account -> {
            if (!encoder.matches(request.currentPassword(), account.getPassword())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(java.util.Map.of("error", "Mật khẩu hiện tại không đúng."));
            }
            account.setPassword(encoder.encode(request.newPassword()));
            accounts.save(account);
            String token = jwt.createToken(account.getUsername());
            setAuthCookie(response, token, Duration.ofMillis(jwt.expirationMillis()));
            return ResponseEntity.ok(new LoginResponse(token, "Bearer"));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(java.util.Map.of("error", "Admin không tồn tại.")));
    }

    private void setAuthCookie(HttpServletResponse response, String token, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("admin_token", token)
                .httpOnly(true).secure(cookieSecure).sameSite("Strict").path("/").maxAge(maxAge).build().toString());
    }
}
