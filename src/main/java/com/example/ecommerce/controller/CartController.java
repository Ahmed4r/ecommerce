package com.example.ecommerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.ecommerce.dto.ApiDtos.CartItemResponse;
import com.example.ecommerce.dto.ApiDtos.CartResponse;
import com.example.ecommerce.dto.ApiDtos.RequestCartItem;
import com.example.ecommerce.dto.ApiResponseMapper;
import com.example.ecommerce.service.CartService;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/v1/carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<List<CartResponse>> getAllCarts() {
        return ResponseEntity.ok(cartService.getAllCarts().stream()
                .map(ApiResponseMapper::toResponse)
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CartResponse> getCartById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(cartService.getCartById(id)));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<CartResponse> getCartByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(cartService.getCartByCustomerId(customerId)));
    }

    @PostMapping("/customer/{customerId}")
    public ResponseEntity<CartResponse> createCart(@PathVariable Long customerId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseMapper.toResponse(cartService.createCart(customerId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCart(@PathVariable Long id) {
        cartService.deleteCart(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{cartId}/items")
    public ResponseEntity<CartItemResponse> addCartItem(
            @PathVariable Long cartId,
            @Valid @RequestBody RequestCartItem request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseMapper.toResponse(cartService.addCartItem(cartId, request)));
    }

    @GetMapping("/{cartId}/items")
    public ResponseEntity<List<CartItemResponse>> getCartItems(@PathVariable Long cartId) {
        return ResponseEntity.ok(cartService.getCartItems(cartId).stream()
                .map(ApiResponseMapper::toResponse)
                .toList());
    }

    @DeleteMapping("/{cartId}/items/{itemId}")
    public ResponseEntity<Void> deleteCartItem(@PathVariable Long cartId, @PathVariable Long itemId) {
        cartService.deleteItemById(cartId, itemId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{cartId}/items/{itemId}")
    public ResponseEntity<CartItemResponse> updateCartQuantity(
            @PathVariable Long cartId,
            @PathVariable Long itemId,
            @RequestParam Integer quantity) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(
                cartService.updateQuantity(cartId, itemId, quantity)));
    }

    @PostMapping("/{cartId}/checkout")
    public ResponseEntity<Void> checkout(@PathVariable Long cartId) {
        cartService.processCheckout(cartId);
        return ResponseEntity.noContent().build();
    }
}
