package com.kb.tradeon.config;

import com.kb.tradeon.domain.UserRole;
import com.kb.tradeon.service.AuthService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SeedUserConfig {

    @Bean
    ApplicationRunner seedUsers(AuthService authService) {
        return args -> {
            authService.ensureSeedUser("admin", "admin1234", "관리자", UserRole.ADMIN);
            authService.ensureSeedUser("testuser", "test1234", "테스트 사용자", UserRole.USER);
        };
    }
}
