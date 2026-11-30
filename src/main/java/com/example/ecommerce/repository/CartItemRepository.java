package com.example.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.ecommerce.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    boolean existsByProduct_ProductId(Long productId);

    boolean existsByCartId(Long cartId);

    Optional<CartItem> findByCart_IdAndProduct_ProductId(Long cartId, Long productId);

    List<CartItem> findByCartId(Long cartId);
    
}