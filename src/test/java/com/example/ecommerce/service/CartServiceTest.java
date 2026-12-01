package com.example.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.ecommerce.entity.Cart;
import com.example.ecommerce.entity.CartItem;
import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.entity.Inventory;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.exceptions.InsufficientStockException;
import com.example.ecommerce.repository.CartItemRepository;
import com.example.ecommerce.repository.CartRepository;
import com.example.ecommerce.repository.CustomerRepository;
import com.example.ecommerce.repository.InventoryRepository;
import com.example.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private OrderService orderService;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartService(
                productRepository,
                cartRepository,
                customerRepository,
                cartItemRepository,
                inventoryRepository,
                orderService);
    }

    @Test
    void checkoutCreatesOrderDeductsInventoryAndClearsCart() {
        Cart cart = org.mockito.Mockito.mock(Cart.class);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        Product product = org.mockito.Mockito.mock(Product.class);
        CartItem cartItem = org.mockito.Mockito.mock(CartItem.class);
        Inventory inventory = org.mockito.Mockito.mock(Inventory.class);

        when(cartRepository.findById(12L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(12L)).thenReturn(List.of(cartItem));
        when(cart.getCustomer()).thenReturn(customer);
        when(customer.getId()).thenReturn(34L);
        when(cartItem.getProduct()).thenReturn(product);
        when(cartItem.getQuantity()).thenReturn(2);
        when(product.getProductId()).thenReturn(56L);
        when(product.getPrice()).thenReturn(new BigDecimal("12.50"));
        when(inventoryRepository.findByProductIdForUpdate(56L)).thenReturn(Optional.of(inventory));
        when(inventory.getQuantity()).thenReturn(5);

        cartService.processCheckout(12L);

        verify(orderService).createOrder(eq(34L), argThat(orderItems ->
                orderItems.size() == 1
                        && orderItems.get(0).getProduct() == product
                        && orderItems.get(0).getQuantity() == 2
                        && orderItems.get(0).getUnitPrice().equals(new BigDecimal("12.50"))));
        verify(inventory).setQuantity(3);
        verify(inventoryRepository).save(inventory);
        verify(cartItemRepository).deleteAll(List.of(cartItem));
    }

    @Test
    void checkoutRejectsInsufficientStockWithoutCreatingOrderOrClearingCart() {
        Cart cart = org.mockito.Mockito.mock(Cart.class);
        Product product = org.mockito.Mockito.mock(Product.class);
        CartItem cartItem = org.mockito.Mockito.mock(CartItem.class);
        Inventory inventory = org.mockito.Mockito.mock(Inventory.class);

        when(cartRepository.findById(12L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(12L)).thenReturn(List.of(cartItem));
        when(cartItem.getProduct()).thenReturn(product);
        when(cartItem.getQuantity()).thenReturn(3);
        when(product.getProductId()).thenReturn(56L);
        when(product.getName()).thenReturn("Widget");
        when(inventoryRepository.findByProductIdForUpdate(56L)).thenReturn(Optional.of(inventory));
        when(inventory.getQuantity()).thenReturn(2);
        when(inventory.getProduct()).thenReturn(product);

        assertThrows(InsufficientStockException.class, () -> cartService.processCheckout(12L));

        verifyNoInteractions(orderService);
        verify(inventory, never()).setQuantity(org.mockito.ArgumentMatchers.anyInt());
        verify(cartItemRepository, never()).deleteAll(org.mockito.ArgumentMatchers.<CartItem>anyList());
    }

    @Test
    void checkoutRejectsEmptyCart() {
        when(cartRepository.findById(12L)).thenReturn(Optional.of(org.mockito.Mockito.mock(Cart.class)));
        when(cartItemRepository.findByCartId(12L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> cartService.processCheckout(12L));

        verifyNoInteractions(orderService, inventoryRepository);
        verify(cartItemRepository, never()).deleteAll(org.mockito.ArgumentMatchers.<CartItem>anyList());
    }
}
