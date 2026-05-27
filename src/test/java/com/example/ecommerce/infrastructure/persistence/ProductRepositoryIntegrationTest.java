package com.example.ecommerce.infrastructure.persistence;

import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.ProductRepository;
import com.example.ecommerce.domain.specification.ProductSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class ProductRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ecommerce_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
    }

    @Autowired
    private ProductRepository productRepository;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        productRepository.findAll().forEach(p -> productRepository.delete(p));
        testProduct = new Product("Test Product", "A test product description",
                BigDecimal.valueOf(99.99), 10, "ELECTRONICS");
    }

    @Test
    void shouldSaveAndFindProductById() {
        Product saved = productRepository.save(testProduct);
        assertNotNull(saved.getId());
        assertTrue(saved.isActive());

        Optional<Product> found = productRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Test Product", found.get().getName());
        assertEquals(BigDecimal.valueOf(99.99), found.get().getPrice());
        assertEquals(10, found.get().getStockQuantity());
        assertEquals("ELECTRONICS", found.get().getCategory());
        assertNotNull(found.get().getCreatedAt());
        assertNotNull(found.get().getUpdatedAt());
    }

    @Test
    void shouldFindAllActiveProducts() {
        productRepository.save(new Product("Active 1", "Desc", BigDecimal.TEN, 5, "BOOKS"));
        Product inactive = new Product("Inactive", "Desc", BigDecimal.ONE, 0, "BOOKS");
        inactive.setActive(false);
        productRepository.save(inactive);
        productRepository.save(new Product("Active 2", "Desc", BigDecimal.valueOf(20), 3, "TOYS"));

        List<Product> activeProducts = productRepository.findAllActive();
        assertEquals(2, activeProducts.size());
        assertTrue(activeProducts.stream().allMatch(Product::isActive));
    }

    @Test
    void shouldFindAllProducts() {
        productRepository.save(new Product("A", "Desc", BigDecimal.TEN, 1, "CAT1"));
        productRepository.save(new Product("B", "Desc", BigDecimal.valueOf(20), 2, "CAT2"));

        List<Product> all = productRepository.findAll();
        assertEquals(2, all.size());
    }

    @Test
    void shouldSearchByName() {
        productRepository.save(new Product("Smartphone", "Latest model", BigDecimal.valueOf(999), 5, "ELECTRONICS"));
        productRepository.save(new Product("Smartwatch", "Wearable", BigDecimal.valueOf(299), 10, "ELECTRONICS"));
        productRepository.save(new Product("Book", "A novel", BigDecimal.TEN, 20, "BOOKS"));

        ProductSpecification spec = new ProductSpecification().withName("smart");
        List<Product> results = productRepository.findBySpecification(spec);

        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(p -> p.getName().toLowerCase().contains("smart")));
    }

    @Test
    void shouldSearchByCategory() {
        productRepository.save(new Product("Laptop", "Powerful", BigDecimal.valueOf(1500), 3, "ELECTRONICS"));
        productRepository.save(new Product("Chair", "Comfortable", BigDecimal.valueOf(200), 10, "FURNITURE"));

        ProductSpecification spec = new ProductSpecification().withCategory("FURNITURE");
        List<Product> results = productRepository.findBySpecification(spec);

        assertEquals(1, results.size());
        assertEquals("Chair", results.getFirst().getName());
    }

    @Test
    void shouldSearchByPriceRange() {
        productRepository.save(new Product("Cheap", "Budget", BigDecimal.valueOf(10), 10, "GENERAL"));
        productRepository.save(new Product("Medium", "Mid-range", BigDecimal.valueOf(50), 10, "GENERAL"));
        productRepository.save(new Product("Expensive", "Premium", BigDecimal.valueOf(100), 10, "GENERAL"));

        ProductSpecification spec = new ProductSpecification()
                .withMinPrice(BigDecimal.valueOf(20))
                .withMaxPrice(BigDecimal.valueOf(80));
        List<Product> results = productRepository.findBySpecification(spec);

        assertEquals(1, results.size());
        assertEquals("Medium", results.getFirst().getName());
    }

    @Test
    void shouldSearchByMultipleCriteria() {
        productRepository.save(new Product("Gaming Laptop", "High-end", BigDecimal.valueOf(2000), 5, "ELECTRONICS"));
        productRepository.save(new Product("Office Laptop", "Business", BigDecimal.valueOf(800), 8, "ELECTRONICS"));
        productRepository.save(new Product("Gaming Mouse", "RGB", BigDecimal.valueOf(80), 15, "ELECTRONICS"));

        ProductSpecification spec = new ProductSpecification()
                .withName("laptop")
                .withCategory("ELECTRONICS")
                .withMinPrice(BigDecimal.valueOf(500));
        List<Product> results = productRepository.findBySpecification(spec);

        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(p -> p.getName().toLowerCase().contains("laptop")));
    }

    @Test
    void shouldSearchByActiveFlag() {
        Product active1 = new Product("Active Only", "Desc", BigDecimal.TEN, 5, "TEST");
        productRepository.save(active1);
        Product inactive = new Product("Hidden", "Desc", BigDecimal.ONE, 0, "TEST");
        inactive.setActive(false);
        productRepository.save(inactive);

        ProductSpecification spec = new ProductSpecification().withActive(true);
        List<Product> results = productRepository.findBySpecification(spec);

        assertEquals(1, results.size());
        assertEquals("Active Only", results.getFirst().getName());
    }

    @Test
    void shouldUpdateProduct() {
        Product saved = productRepository.save(testProduct);

        saved.setName("Updated Product");
        saved.setPrice(BigDecimal.valueOf(149.99));
        saved.setStockQuantity(20);
        productRepository.save(saved);

        Optional<Product> found = productRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Updated Product", found.get().getName());
        assertEquals(BigDecimal.valueOf(149.99), found.get().getPrice());
        assertEquals(20, found.get().getStockQuantity());
    }

    @Test
    void shouldDeleteProduct() {
        Product saved = productRepository.save(testProduct);
        assertTrue(productRepository.existsById(saved.getId()));

        productRepository.delete(saved);
        assertFalse(productRepository.existsById(saved.getId()));
    }

    @Test
    void shouldCheckExistsById() {
        assertFalse(productRepository.existsById(999L));
        Product saved = productRepository.save(testProduct);
        assertTrue(productRepository.existsById(saved.getId()));
    }
}
