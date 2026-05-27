package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.User;
import com.example.ecommerce.domain.repository.UserRepository;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataUserRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepositoryImpl implements UserRepository {

    private final SpringDataUserRepository springRepository;
    private final EntityMapper mapper;

    public UserRepositoryImpl(SpringDataUserRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<User> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByAuth0UserId(String auth0UserId) {
        return springRepository.findByAuth0UserId(auth0UserId).map(mapper::toDomain);
    }

    @Override
    public User save(User user) {
        var entity = mapper.toEntity(user);
        var saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public void delete(User user) {
        springRepository.delete(mapper.toEntity(user));
    }
}
