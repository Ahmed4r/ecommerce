package com.example.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String description,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record CustomerResponse(
            Long id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String address,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ProductResponse(
            Long productId,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            CategoryResponse category,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record InventoryResponse(
            Long id,
            ProductResponse product,
            Integer quantity,
            LocalDateTime updatedAt) {
    }

    public record CartResponse(
            Long id,
            CustomerResponse customer,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record CartItemResponse(
            Long id,
            ProductResponse product,
            Integer quantity,
            CartResponse cart) {
    }

    public record OrderResponse(
            Long id,
            CustomerResponse customer,
            String status,
            BigDecimal totalAmount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record OrderItemResponse(
            Long id,
            OrderResponse order,
            ProductResponse product,
            Integer quantity,
            BigDecimal unitPrice) {
    }

    public record RequestCartItem(
            @NotNull Long productId,
            @NotNull @Positive Integer quantity) {
    }
}
