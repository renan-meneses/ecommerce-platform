package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.ProductRepository;
import com.example.ecommerce.domain.specification.ProductSpecification;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataProductRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ProductRepositoryImpl implements ProductRepository {

    private final SpringDataProductRepository springRepository;
    private final EntityMapper mapper;

    public ProductRepositoryImpl(SpringDataProductRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Product> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Product> findAll() {
        return springRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Product> findAllActive() {
        return springRepository.findByActiveTrue().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Product> findBySpecification(ProductSpecification spec) {
        return springRepository.search(
                spec.getName(),
                spec.getCategory(),
                spec.getMinPrice(),
                spec.getMaxPrice(),
                spec.getActive()
        ).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Product save(Product product) {
        var entity = mapper.toEntity(product);
        var saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public void delete(Product product) {
        springRepository.delete(mapper.toEntity(product));
    }

    @Override
    public boolean existsById(Long id) {
        return springRepository.existsById(id);
    }
}
