package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.ProductRequest;
import com.example.ecommerce.application.dto.ProductResponse;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.domain.exception.ProductNotFoundException;
import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.ProductRepository;
import com.example.ecommerce.domain.specification.ProductSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CurrentUserPort currentUserPort;

    @Mock
    private AuditLogger auditLogger;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, currentUserPort, auditLogger);
    }

    @Test
    void shouldCreateProduct() {
        ProductRequest request = new ProductRequest("New Product", "Description",
                BigDecimal.valueOf(49.99), 20, "BOOKS");

        Product savedProduct = new Product("New Product", "Description",
                BigDecimal.valueOf(49.99), 20, "BOOKS");
        savedProduct.setId(1L);
        savedProduct.setActive(true);

        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);
        when(currentUserPort.getCurrentUserId()).thenReturn(1L);

        ProductResponse response = productService.create(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("New Product", response.name());
        assertEquals("BOOKS", response.category());
        assertTrue(response.active());

        verify(productRepository).save(productCaptor.capture());
        Product captured = productCaptor.getValue();
        assertEquals("New Product", captured.getName());
        assertEquals(BigDecimal.valueOf(49.99), captured.getPrice());

        verify(auditLogger).log(eq("CREATE"), eq("PRODUCT"), eq(1L), eq(1L), anyString());
    }

    @Test
    void shouldUpdateProduct() {
        Long productId = 1L;
        ProductRequest request = new ProductRequest("Updated Name", "Updated Desc",
                BigDecimal.valueOf(79.99), 15, "ELECTRONICS");

        Product existingProduct = new Product("Old Name", "Old Desc",
                BigDecimal.valueOf(99.99), 10, "OTHER");
        existingProduct.setId(productId);
        existingProduct.setActive(true);

        when(productRepository.findById(productId)).thenReturn(Optional.of(existingProduct));
        when(productRepository.save(any(Product.class))).thenReturn(existingProduct);
        when(currentUserPort.getCurrentUserId()).thenReturn(1L);

        ProductResponse response = productService.update(productId, request);

        assertEquals("Updated Name", response.name());
        assertEquals("Updated Desc", response.description());
        assertEquals(BigDecimal.valueOf(79.99), response.price());
        assertEquals(15, response.stockQuantity());
        assertEquals("ELECTRONICS", response.category());

        verify(productRepository).findById(productId);
        verify(productRepository).save(existingProduct);
        verify(auditLogger).log(eq("UPDATE"), eq("PRODUCT"), eq(productId), eq(1L), anyString());
    }

    @Test
    void shouldFindProductById() {
        Long productId = 1L;
        Product product = new Product("Test", "Desc", BigDecimal.TEN, 5, "TOYS");
        product.setId(productId);
        product.setActive(true);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        ProductResponse response = productService.findById(productId);

        assertEquals(productId, response.id());
        assertEquals("Test", response.name());
    }

    @Test
    void shouldThrowProductNotFoundException() {
        Long productId = 999L;
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.findById(productId));
    }

    @Test
    void shouldFindAllActiveProducts() {
        Product p1 = new Product("A", "Desc1", BigDecimal.TEN, 5, "CAT1");
        p1.setId(1L);
        p1.setActive(true);
        Product p2 = new Product("B", "Desc2", BigDecimal.valueOf(20), 3, "CAT2");
        p2.setId(2L);
        p2.setActive(true);

        when(productRepository.findAllActive()).thenReturn(List.of(p1, p2));

        List<ProductResponse> results = productService.findAllActive();

        assertEquals(2, results.size());
        assertEquals("A", results.get(0).name());
        assertEquals("B", results.get(1).name());
    }

    @Test
    void shouldSearchWithSpecification() {
        ProductSpecification spec = new ProductSpecification().withCategory("BOOKS");
        Product p1 = new Product("Book A", "Desc", BigDecimal.TEN, 5, "BOOKS");
        p1.setId(1L);
        p1.setActive(true);

        when(productRepository.findBySpecification(spec)).thenReturn(List.of(p1));

        List<ProductResponse> results = productService.search(spec);

        assertEquals(1, results.size());
        assertEquals("Book A", results.getFirst().name());
    }

    @Test
    void shouldDeleteProduct() {
        Long productId = 1L;
        Product product = new Product("Test", "Desc", BigDecimal.TEN, 5, "TOYS");
        product.setId(productId);
        product.setActive(true);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(currentUserPort.getCurrentUserId()).thenReturn(1L);

        productService.delete(productId);

        assertFalse(product.isActive());
        verify(productRepository).save(product);
        verify(auditLogger).log(eq("DELETE"), eq("PRODUCT"), eq(productId), eq(1L), anyString());
    }

    @Test
    void shouldThrowOnDeleteNonExistentProduct() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> productService.delete(999L));
    }

    @Test
    void shouldThrowOnUpdateNonExistentProduct() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        ProductRequest request = new ProductRequest("Nope", "Nope", BigDecimal.ONE, 1, "NOPE");
        assertThrows(ProductNotFoundException.class, () -> productService.update(999L, request));
    }
}
