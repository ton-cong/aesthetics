package com.example.aesthetics.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

@Configuration
@ConditionalOnProperty(name = "app.admin.seed-enabled", havingValue = "true", matchIfMissing = true)
public class AdminSeedConfiguration {
    @Bean
    CommandLineRunner seedAdmin(AccountRepository repository, PasswordEncoder encoder,
                                @Value("${app.admin.username:}") String username,
                                @Value("${app.admin.password:}") String password,
                                @Value("${app.admin.reset-password:false}") boolean resetPassword) {
        return args -> {
            if (repository.count() > 0) {
                if (resetPassword && StringUtils.hasText(username) && StringUtils.hasText(password)) {
                    repository.findByUsername(username.trim()).ifPresent(account -> {
                        account.setPassword(encoder.encode(password));
                        repository.save(account);
                    });
                }
                return;
            }
            if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
                throw new IllegalStateException("ADMIN_USERNAME and ADMIN_PASSWORD are required when accounts is empty");
            }
            repository.save(new Account(username.trim(), encoder.encode(password)));
        };
    }

}
