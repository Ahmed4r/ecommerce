package com.example.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.repository.CustomerRepository;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private CustomerRepository customerRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, orderItemRepository, customerRepository);
    }

    @Test
    void createOrderLinksItemsAndCalculatesTotal() {
        Customer customer = new Customer();
        Product product = new Product();
        OrderItem orderItem = new OrderItem(null, product, 3, new BigDecimal("4.25"));

        when(customerRepository.findById(7L)).thenReturn(Optional.of(customer));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.createOrder(7L, List.of(orderItem));

        assertEquals(new BigDecimal("12.75"), order.getTotalAmount());
        assertSame(order, orderItem.getOrder());
        verify(orderItemRepository).saveAll(List.of(orderItem));
    }

    @Test
    void updateOrderStatusNormalizesAllowedStatus() {
        Order order = new Order();
        when(orderRepository.findById(8L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order result = orderService.updateOrderStatus(8L, " shipped ");

        assertEquals("SHIPPED", result.getStatus());
    }

    @Test
    void updateOrderStatusRejectsUnknownStatus() {
        when(orderRepository.findById(8L)).thenReturn(Optional.of(new Order()));

        assertThrows(IllegalArgumentException.class, () -> orderService.updateOrderStatus(8L, "UNKNOWN"));

        verifyNoInteractions(orderItemRepository);
    }
}
