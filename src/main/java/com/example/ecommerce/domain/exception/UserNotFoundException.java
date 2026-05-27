package com.example.ecommerce.domain.exception;

public class UserNotFoundException extends RuntimeException {
    private final String auth0UserId;

    public UserNotFoundException(String auth0UserId) {
        super("User not found: " + auth0UserId);
        this.auth0UserId = auth0UserId;
    }

    public UserNotFoundException(Long userId) {
        super("User not found with id: " + userId);
        this.auth0UserId = null;
    }

    public String getAuth0UserId() { return auth0UserId; }
}
