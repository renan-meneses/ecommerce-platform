package com.example.ecommerce.infrastructure.security;

import com.example.ecommerce.application.dto.ProductRequest;
import com.example.ecommerce.application.dto.ProductResponse;
import com.example.ecommerce.application.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SecurityTest {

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
        registry.add("cors.allowed-origins", () -> "http://localhost:3000");
        registry.add("auth0.domain", () -> "test-domain.auth0.com");
        registry.add("auth0.audience", () -> "https://api.example.com");
        registry.add("auth0.issuer-uri",
                () -> "https://test-domain.auth0.com/");
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> "https://test-domain.auth0.com/");
        registry.add("ecommerce.rate-limiting.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    void shouldAllowPublicAccessToGetProducts() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowPublicAccessToGetProductById() throws Exception {
        when(productService.findById(1L)).thenReturn(
                new ProductResponse(1L, "Test", "Desc", BigDecimal.TEN, 5,
                        "CAT", true, 0, null, null));

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectUnauthenticatedCreateProduct() throws Exception {
        ProductRequest request = new ProductRequest("New", "Desc",
                BigDecimal.TEN, 5, "CAT");

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedUpdateProduct() throws Exception {
        ProductRequest request = new ProductRequest("Updated", "Desc",
                BigDecimal.TEN, 5, "CAT");

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "create:products")
    void shouldAllowAuthenticatedUserWithCorrectAuthorityToCreateProduct() throws Exception {
        ProductRequest request = new ProductRequest("New", "Desc",
                BigDecimal.TEN, 5, "CAT");

        when(productService.create(any(ProductRequest.class))).thenReturn(
                new ProductResponse(1L, "New", "Desc", BigDecimal.TEN, 5,
                        "CAT", true, 0, null, null));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(authorities = "update:products")
    void shouldAllowAuthenticatedUserWithCorrectAuthorityToUpdateProduct() throws Exception {
        ProductRequest request = new ProductRequest("Updated", "Desc",
                BigDecimal.TEN, 5, "CAT");

        when(productService.update(any(Long.class), any(ProductRequest.class))).thenReturn(
                new ProductResponse(1L, "Updated", "Desc", BigDecimal.TEN, 5,
                        "CAT", true, 0, null, null));

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "delete:products")
    void shouldAllowAuthenticatedUserWithCorrectAuthorityToDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(authorities = "read:products")
    void shouldRejectUserWithoutCreateAuthority() throws Exception {
        ProductRequest request = new ProductRequest("New", "Desc",
                BigDecimal.TEN, 5, "CAT");

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "read:products")
    void shouldRejectUserWithoutUpdateAuthority() throws Exception {
        ProductRequest request = new ProductRequest("Updated", "Desc",
                BigDecimal.TEN, 5, "CAT");

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "read:products")
    void shouldRejectUserWithoutDeleteAuthority() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnauthenticatedCartAccess() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedOrderAccess() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedReviewCreation() throws Exception {
        mockMvc.perform(post("/api/v1/products/1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Great\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowPublicAccessToHealthEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowPublicAccessToSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectAuthenticatedUserAccessingAdminEndpointWithoutAdminRole() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isUnauthorized());
    }
}
