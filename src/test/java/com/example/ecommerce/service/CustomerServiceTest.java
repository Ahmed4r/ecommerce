package com.example.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.exceptions.ResourceNotFoundException;
import com.example.ecommerce.repository.CartRepository;
import com.example.ecommerce.repository.CustomerRepository;
import com.example.ecommerce.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private OrderRepository orderRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, cartRepository, orderRepository);
    }

    @Test
    void updateAllowsKeepingOwnEmailAndNormalizesIt() {
        Customer existing = new Customer("Ahmed", "Ali", "ahmed@example.com", null, null);
        Customer update = new Customer("Ahmed", "Ali", " AHMED@EXAMPLE.COM ", null, null);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailIgnoreCaseAndIdNot("ahmed@example.com", 1L)).thenReturn(false);
        when(customerRepository.save(existing)).thenReturn(existing);

        Customer result = customerService.updateCustomer(1L, update);

        assertEquals("ahmed@example.com", result.getEmail());
    }

    @Test
    void updateRejectsEmailUsedByAnotherCustomer() {
        Customer existing = new Customer("Ahmed", "Ali", "ahmed@example.com", null, null);
        Customer update = new Customer("Ahmed", "Ali", "other@example.com", null, null);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailIgnoreCaseAndIdNot("other@example.com", 1L)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> customerService.updateCustomer(1L, update));
    }

    @Test
    void deleteRejectsCustomersWithOrders() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(new Customer()));
        when(orderRepository.existsByCustomerId(1L)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> customerService.deleteCustomer(1L));

        verifyNoInteractions(cartRepository);
    }

    @Test
    void deleteRemovesUnassociatedCustomer() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(new Customer()));
        when(orderRepository.existsByCustomerId(1L)).thenReturn(false);
        when(cartRepository.existsByCustomerId(1L)).thenReturn(false);

        customerService.deleteCustomer(1L);

        verify(customerRepository).deleteById(1L);
    }

    @Test
    void deleteMissingCustomerThrowsNotFound() {
        when(customerRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> customerService.deleteCustomer(1L));

        verifyNoInteractions(orderRepository, cartRepository);
    }
}
