package com.example.ecommerce.service;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.exceptions.ResourceNotFoundException;
import com.example.ecommerce.repository.CartRepository;
import com.example.ecommerce.repository.CustomerRepository;
import com.example.ecommerce.repository.OrderRepository;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;

    public CustomerService(CustomerRepository customerRepository, CartRepository cartRepository,
            OrderRepository orderRepository) {
        this.customerRepository = customerRepository;
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
    }

    // public List<Customer> getAllCustomers() {
    // return customerRepository.findAll();
    // }

    public Page<Customer> getAllCustomers(int pageNumber, int pageSize, String sortBy, String direction) {
        if (!"ASC".equalsIgnoreCase(direction) && !"DESC".equalsIgnoreCase(direction)) {
            throw new IllegalArgumentException("Invalid direction. Must be either 'ASC' or 'DESC'.");
        }
        List<String> allowedFields = List.of("firstName", "lastName", "email", "phone", "createdAt");

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }

        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        return customerRepository.findAll(pageable);
    }

    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    public Customer createCustomer(Customer customer) {
        String email = normalizeEmail(customer.getEmail());
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Customer email already exists");
        }
        customer.setEmail(email);
        if (customer.getFirstName() == null || customer.getFirstName().isBlank()) {
            throw new IllegalArgumentException("Customer first name cannot be null or blank");
        }
        validatePhone(customer.getPhone());

        return customerRepository.save(customer);
    }

    public Customer updateCustomer(Long id, Customer customer) {
        Customer existing = getCustomerById(id);
        String email = normalizeEmail(customer.getEmail());
        if (customerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new IllegalArgumentException("Customer email already exists");
        }
        validatePhone(customer.getPhone());

        existing.setFirstName(customer.getFirstName());
        existing.setLastName(customer.getLastName());
        existing.setEmail(email);
        existing.setPhone(customer.getPhone());
        existing.setAddress(customer.getAddress());
        return customerRepository.save(existing);
    }

    public void deleteCustomer(Long id) {
        if (id == null) {
            throw new ResourceNotFoundException("Customer not found with id: null");
        }
        getCustomerById(id);
        if (orderRepository.existsByCustomerId(id) || cartRepository.existsByCustomerId(id)) {
            throw new IllegalArgumentException(
                    "Cannot delete customer with id: " + id + " as it is associated with existing orders or carts.");
        }
        customerRepository.deleteById(id);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Customer email cannot be null or blank");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePhone(String phone) {
        if (phone != null && !phone.isBlank() && !phone.matches("^\\+?[1-9]\\d{7,14}$")) {
            throw new IllegalArgumentException("Invalid phone number");
        }
    }
}
