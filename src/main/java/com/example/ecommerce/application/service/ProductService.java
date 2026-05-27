package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.ProductRequest;
import com.example.ecommerce.application.dto.ProductResponse;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.domain.exception.ProductNotFoundException;
import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.ProductRepository;
import com.example.ecommerce.domain.specification.ProductSpecification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CurrentUserPort currentUserPort;
    private final AuditLogger auditLogger;

    public ProductService(ProductRepository productRepository,
                          CurrentUserPort currentUserPort,
                          AuditLogger auditLogger) {
        this.productRepository = productRepository;
        this.currentUserPort = currentUserPort;
        this.auditLogger = auditLogger;
    }

    public List<ProductResponse> findAllActive() {
        return productRepository.findAllActive().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> search(ProductSpecification spec) {
        return productRepository.findBySpecification(spec).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(
                request.name(),
                request.description(),
                request.price(),
                request.stockQuantity(),
                request.category()
        );
        product = productRepository.save(product);

        auditLogger.log("CREATE", "PRODUCT", product.getId(),
                currentUserPort.getCurrentUserId(), "Created product: " + product.getName());

        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setCategory(request.category());

        product = productRepository.save(product);

        auditLogger.log("UPDATE", "PRODUCT", product.getId(),
                currentUserPort.getCurrentUserId(), "Updated product: " + product.getName());

        return toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        product.deactivate();
        productRepository.save(product);

        auditLogger.log("DELETE", "PRODUCT", id,
                currentUserPort.getCurrentUserId(), "Deactivated product: " + product.getName());
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getCategory(),
                product.isActive(),
                product.getVersion(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
