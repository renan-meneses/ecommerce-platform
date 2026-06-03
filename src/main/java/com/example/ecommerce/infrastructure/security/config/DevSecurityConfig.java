package com.example.ecommerce.infrastructure.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Instant;
import java.util.Map;

@Configuration
@Profile("dev")
public class DevSecurityConfig {

    @Bean
    public JwtDecoder jwtDecoder() {
        return token -> {
            if ("test-token".equals(token)) {
                return new Jwt(
                        token,
                        Instant.now(),
                        Instant.now().plusSeconds(3600),
                        Map.of("alg", "none"),
                        Map.of(
                                "sub", "dev-user",
                                "permissions", java.util.List.of("read:products", "create:products", "update:products", "delete:products"),
                                "https://ecommerce.com/roles", java.util.List.of("ADMIN")
                        )
                );
            }
            throw new JwtException("Invalid token: " + token);
        };
    }
}
