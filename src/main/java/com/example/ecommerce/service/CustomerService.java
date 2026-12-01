package com.example.ecommerce.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.ecommerce.entity.Customer;
import com.example.ecommerce.exceptions.ResourceNotFoundException;
import com.example.ecommerce.repository.CustomerRepository;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // public List<Customer> getAllCustomers() {
    //     return customerRepository.findAll();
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
        if (customer.getEmail() == null || customer.getEmail().isBlank()) {
            throw new IllegalArgumentException("Customer email cannot be null or blank");
        }
        if (customerRepository.findByEmail(customer.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Customer email already exists");
        }
        if (customer.getFirstName() == null || customer.getFirstName().isBlank()) {
            throw new IllegalArgumentException("Customer first name cannot be null or blank");
        }
        String emailRegex = "^(?=.{1,64}@)[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*@"
                + "[^-][A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*(\\.[A-Za-z]{2,})$";
        if (!customer.getEmail().matches(emailRegex)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        if (customer.getPhone() != null
                && !customer.getPhone().isBlank()
                && !customer.getPhone().matches("^\\+?[1-9]\\d{7,14}$")) {

            throw new IllegalArgumentException("Invalid phone number");
        }

        return customerRepository.save(customer);
    }

    public Customer updateCustomer(Long id, Customer customer) {
        Customer existing = getCustomerById(id);
        existing.setFirstName(customer.getFirstName());
        existing.setLastName(customer.getLastName());
        existing.setEmail(customer.getEmail());
        existing.setPhone(customer.getPhone());
        existing.setAddress(customer.getAddress());
        return customerRepository.save(existing);
    }

    public void deleteCustomer(Long id) {
        if (id == null || !customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        if (customerRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "Cannot delete customer with id: " + id + " as it is associated with existing orders or carts.");
        }
        customerRepository.deleteById(id);
    }
}
