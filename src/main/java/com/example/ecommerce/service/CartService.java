package com.example.ecommerce.service;

import com.example.ecommerce.repository.ProductRepository;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.ecommerce.dto.RequestCartItem;
import com.example.ecommerce.entity.Cart;
import com.example.ecommerce.entity.CartItem;
import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.entity.Inventory;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.exceptions.CartAlreadyExistsException;
import com.example.ecommerce.exceptions.InsufficientStockException;
import com.example.ecommerce.exceptions.ResourceNotFoundException;
import com.example.ecommerce.repository.CartItemRepository;
import com.example.ecommerce.repository.CartRepository;
import com.example.ecommerce.repository.CustomerRepository;
import com.example.ecommerce.repository.InventoryRepository;

@Service
public class CartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final CartItemRepository cartItemRepository;

    private final InventoryRepository inventoryRepository;

    public CartService(ProductRepository productRepository, CartRepository cartRepository,
            CustomerRepository customerRepository, CartItemRepository cartItemRepository,
            InventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
        this.customerRepository = customerRepository;
        this.cartItemRepository = cartItemRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public List<Cart> getAllCarts() {
        return cartRepository.findAll();
    }

    public Cart getCartById(Long id) {
        return cartRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found with id: " + id));
    }

    public Cart getCartByCustomerId(Long customerId) {
        return cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for customer id: " + customerId));
    }

    public Cart createCart(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + customerId));
        if (cartRepository.existsByCustomerId(customerId)) {
            throw new CartAlreadyExistsException("Customer already has an active cart");
        }

        return cartRepository.save(new Cart(customer));

    }

    public void deleteCart(Long id) {
        if (id == null || !cartRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cart not found with id: " + id);
        } else {
            List<CartItem> items = cartItemRepository.findByCartId(id);
            if (!items.isEmpty()) {
                throw new IllegalArgumentException(
                        "Cannot delete cart with id: " + id + " as it has associated items.");
            }
        }
        cartRepository.deleteById(id);
    }

    // cart - product
    public CartItem addCartItem(Long cartId, RequestCartItem request) {

        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart not found with id: " + cartId));

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with id: " + request.getProductId()));
        Integer qty = inventoryRepository.getInventoryQuantity(product.getProductId());
        int availableStock = qty != null ? qty : 0;
        CartItem cartItem = cartItemRepository
                .findByCart_IdAndProduct_ProductId(cartId, request.getProductId())
                .map(existingItem -> {
                    int updatedQuantity = existingItem.getQuantity() + request.getQuantity();
                    if (updatedQuantity > availableStock) {
                        throw new InsufficientStockException(
                                "Not enough stock for product: " + product.getName()
                                        + " (available: " + availableStock + ")");
                    }
                    existingItem.setQuantity(updatedQuantity);
                    return existingItem;
                })
                .orElseGet(() -> {
                    if (request.getQuantity() > availableStock) {
                        throw new InsufficientStockException(
                                "Not enough stock for product: " + product.getName()
                                        + " (available: " + availableStock + ")");
                    }
                    return new CartItem(cart, product, request.getQuantity());
                });

        return cartItemRepository.save(cartItem);
    }

    public List<CartItem> getCartItems(Long cartId) {
        if (!cartRepository.existsById(cartId)) {
            throw new ResourceNotFoundException("Cart not found with id: " + cartId);
        }
        return cartItemRepository.findByCartId(cartId);
    }

    public void deleteItemById(Long cartId, Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem not found with id: " + itemId));
        if (!item.getCart().getId().equals(cartId)) {
            throw new ResourceNotFoundException("CartItem " + itemId + " does not belong to Cart " + cartId);
        }
        cartItemRepository.delete(item);
    }

    public CartItem updateQuantity(Long cartId, Long itemId, Integer newQuantity) {
        if (newQuantity == null || newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem not found with id: " + itemId));

        if (!item.getCart().getId().equals(cartId)) {
            throw new ResourceNotFoundException("CartItem " + itemId + " does not belong to Cart " + cartId);
        }

        int availableStock = inventoryRepository.findByProductProductId(item.getProduct().getProductId())
                .map(Inventory::getQuantity)
                .orElse(0);

        if (newQuantity > availableStock) {
            throw new InsufficientStockException(
                    "Not enough stock for product: " + item.getProduct().getName()
                            + " (available: " + availableStock + ")");
        }

        item.setQuantity(newQuantity);
        return cartItemRepository.save(item);
    }
}
