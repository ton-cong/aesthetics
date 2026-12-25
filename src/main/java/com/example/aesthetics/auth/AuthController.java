package com.example.aesthetics.auth;

import com.example.aesthetics.account.AccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AccountRepository accounts, PasswordEncoder encoder,
                          SecurityContextRepository securityContextRepository) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.securityContextRepository = securityContextRepository;
    }

    record LoginRequest(@NotBlank String username, @NotBlank String password) { }
    record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword,
                                 @NotBlank String confirmPassword) { }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                            HttpServletRequest httpRequest, HttpServletResponse response) {
        return accounts.findByUsername(request.username())
                .filter(account -> encoder.matches(request.password(), account.getPassword()))
                .<ResponseEntity<?>>map(account -> {
                    Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                            account.getUsername(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                    securityContextRepository.saveContext(context, httpRequest, response);
                    return ResponseEntity.ok(Map.of("success", true));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Tên đăng nhập hoặc mật khẩu không đúng.")));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/change-password")
    ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                     Authentication authentication) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mật khẩu xác nhận không khớp."));
        }
        if (request.newPassword().length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mật khẩu mới phải có ít nhất 6 ký tự."));
        }
        return accounts.findByUsername(authentication.getName()).map(account -> {
            if (!encoder.matches(request.currentPassword(), account.getPassword())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Mật khẩu hiện tại không đúng."));
            }
            account.setPassword(encoder.encode(request.newPassword()));
            accounts.save(account);
            return ResponseEntity.ok(Map.of("success", true));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Tài khoản admin không tồn tại.")));
    }
}
