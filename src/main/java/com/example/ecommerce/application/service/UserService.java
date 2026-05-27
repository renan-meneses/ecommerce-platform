package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.UpdateProfileRequest;
import com.example.ecommerce.application.dto.UserProfileResponse;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.domain.exception.UserNotFoundException;
import com.example.ecommerce.domain.model.User;
import com.example.ecommerce.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final CurrentUserPort currentUserPort;
    private final AuditLogger auditLogger;

    public UserService(UserRepository userRepository,
                       CurrentUserPort currentUserPort,
                       AuditLogger auditLogger) {
        this.userRepository = userRepository;
        this.currentUserPort = currentUserPort;
        this.auditLogger = auditLogger;
    }

    public UserProfileResponse getCurrentUserProfile() {
        User user = currentUserPort.getCurrentUser();
        return toResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        User user = currentUserPort.getCurrentUser();
        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name());
        }
        user = userRepository.save(user);

        auditLogger.log("UPDATE_PROFILE", "USER", user.getId(),
                user.getId(), "Profile updated");

        return toResponse(user);
    }

    @Transactional
    public User createOrUpdateUser(String auth0UserId, String name, String email, String role) {
        return userRepository.findByAuth0UserId(auth0UserId)
                .map(existingUser -> {
                    existingUser.setName(name);
                    existingUser.setEmail(email);
                    return userRepository.save(existingUser);
                })
                .orElseGet(() -> {
                    User newUser = new User(auth0UserId, name, email,
                            com.example.ecommerce.domain.model.UserRole.valueOf(role));
                    return userRepository.save(newUser);
                });
    }

    private UserProfileResponse toResponse(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getAuth0UserId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
