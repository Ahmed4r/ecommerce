package com.example.ecommerce.specification;

import java.math.BigDecimal;

import org.springframework.data.jpa.domain.Specification;

import com.example.ecommerce.entity.Product;

public class ProductSpecification {
    public static Specification<Product> hasName(String name) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");

    }

    public static Specification<Product> hasPriceGreaterThanOrEqualTo(BigDecimal minPrice) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Product> hasPriceLessThanOrEqualTo(BigDecimal maxPrice) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    public static Specification<Product> hasCategory(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Product> build(
            String name,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Long categoryId) {

        Specification<Product> spec = Specification.unrestricted();

        if (name != null && !name.isBlank()) {
            spec = spec.and(hasName(name));
        }

        if (minPrice != null) {
            spec = spec.and(hasPriceGreaterThanOrEqualTo(minPrice));
        }

        if (maxPrice != null) {
            spec = spec.and(hasPriceLessThanOrEqualTo(maxPrice));
        }

        if (categoryId != null) {
            spec = spec.and(hasCategory(categoryId));
        }

        return spec;
    }
}
