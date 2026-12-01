package com.example.ecommerce.dto;

import com.example.ecommerce.entity.Cart;
import com.example.ecommerce.entity.CartItem;
import com.example.ecommerce.entity.Category;
import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.entity.Inventory;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;

import static com.example.ecommerce.dto.ApiDtos.*;

public final class ApiResponseMapper {

    private ApiResponseMapper() {
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getCreatedAt(),
                category.getUpdatedAt());
    }

    public static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getCreatedAt(),
                customer.getUpdatedAt());
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getProductId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                toResponse(product.getCategory()),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }

    public static InventoryResponse toResponse(Inventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                toResponse(inventory.getProduct()),
                inventory.getQuantity(),
                inventory.getUpdatedAt());
    }

    public static CartResponse toResponse(Cart cart) {
        return new CartResponse(
                cart.getId(),
                toResponse(cart.getCustomer()),
                cart.getCreatedAt(),
                cart.getUpdatedAt());
    }

    public static CartItemResponse toResponse(CartItem cartItem) {
        return new CartItemResponse(
                cartItem.getId(),
                toResponse(cartItem.getProduct()),
                cartItem.getQuantity(),
                toResponse(cartItem.getCart()));
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                toResponse(order.getCustomer()),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }

    public static OrderItemResponse toResponse(OrderItem orderItem) {
        return new OrderItemResponse(
                orderItem.getId(),
                toResponse(orderItem.getOrder()),
                toResponse(orderItem.getProduct()),
                orderItem.getQuantity(),
                orderItem.getUnitPrice());
    }
}
