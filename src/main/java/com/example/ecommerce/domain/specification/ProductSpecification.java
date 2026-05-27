package com.example.ecommerce.domain.specification;

import com.example.ecommerce.domain.model.Product;

import java.math.BigDecimal;
import java.util.function.Predicate;

public class ProductSpecification {

    private String name;
    private String category;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Boolean active;

    public ProductSpecification() {
    }

    public ProductSpecification withName(String name) {
        this.name = name;
        return this;
    }

    public ProductSpecification withCategory(String category) {
        this.category = category;
        return this;
    }

    public ProductSpecification withMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
        return this;
    }

    public ProductSpecification withMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
        return this;
    }

    public ProductSpecification withActive(Boolean active) {
        this.active = active;
        return this;
    }

    public Predicate<Product> toPredicate() {
        Predicate<Product> predicate = product -> true;

        if (name != null && !name.isBlank()) {
            String search = name.toLowerCase();
            predicate = predicate.and(p -> p.getName().toLowerCase().contains(search));
        }
        if (category != null && !category.isBlank()) {
            predicate = predicate.and(p -> category.equalsIgnoreCase(p.getCategory()));
        }
        if (minPrice != null) {
            predicate = predicate.and(p -> p.getPrice().compareTo(minPrice) >= 0);
        }
        if (maxPrice != null) {
            predicate = predicate.and(p -> p.getPrice().compareTo(maxPrice) <= 0);
        }
        if (active != null) {
            predicate = predicate.and(p -> p.isActive() == active);
        }

        return predicate;
    }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public BigDecimal getMinPrice() { return minPrice; }
    public BigDecimal getMaxPrice() { return maxPrice; }
    public Boolean getActive() { return active; }
}
