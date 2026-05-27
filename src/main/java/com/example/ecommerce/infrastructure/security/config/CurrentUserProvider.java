package com.example.ecommerce.infrastructure.security.config;

import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.domain.exception.UserNotFoundException;
import com.example.ecommerce.domain.model.User;
import com.example.ecommerce.domain.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider implements CurrentUserPort {

    private final UserRepository userRepository;

    public CurrentUserProvider(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User getCurrentUser() {
        String auth0UserId = getCurrentAuth0UserId();
        return userRepository.findByAuth0UserId(auth0UserId)
                .orElseThrow(() -> new UserNotFoundException(auth0UserId));
    }

    @Override
    public Long getCurrentUserId() {
        return getCurrentUser().getId();
    }

    @Override
    public String getCurrentAuth0UserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user found");
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return authentication.getName();
    }
}
