package com.example.ecommerce.domain.repository;

import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.specification.ProductSpecification;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(Long id);
    List<Product> findAll();
    List<Product> findAllActive();
    List<Product> findBySpecification(ProductSpecification specification);
    Product save(Product product);
    void delete(Product product);
    boolean existsById(Long id);
}
