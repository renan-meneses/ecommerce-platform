package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.ProductRepository;
import com.example.ecommerce.domain.specification.ProductSpecification;
import com.example.ecommerce.infrastructure.persistence.entity.ProductEntity;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataProductRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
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
        Specification<ProductEntity> jpaSpec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (spec.getName() != null && !spec.getName().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")),
                        "%" + spec.getName().toLowerCase() + "%"));
            }
            if (spec.getCategory() != null && !spec.getCategory().isBlank()) {
                predicates.add(cb.equal(root.get("category"), spec.getCategory()));
            }
            if (spec.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), spec.getMinPrice()));
            }
            if (spec.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), spec.getMaxPrice()));
            }
            if (spec.getActive() != null) {
                predicates.add(cb.equal(root.get("active"), spec.getActive()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return springRepository.findAll(jpaSpec).stream().map(mapper::toDomain).toList();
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
