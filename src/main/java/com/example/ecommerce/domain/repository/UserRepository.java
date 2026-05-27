package com.example.ecommerce.domain.repository;

import com.example.ecommerce.domain.model.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(Long id);
    Optional<User> findByAuth0UserId(String auth0UserId);
    User save(User user);
    void delete(User user);
}
