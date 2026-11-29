package com.example.ecommerce.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.example.ecommerce.entity.Category;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.exceptions.ResourceNotFoundException;
import com.example.ecommerce.repository.CategoryRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.specification.ProductSpecification;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    // get all products
    public Page<Product> getAllProduct(int pageNumbrt, int pageSize, String sortBy,
            String direction) {
        List<String> allowedFields = List.of(
                "name", "price", "stock", "createdAt");

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(pageNumbrt, pageSize, sort);

        return productRepository.findAll(pageable);
    }

    // sort,pagination by category
    public Page<Product> getProductsByCategory(Long categoryId, int pageNumbrt, int pageSize, String sortBy,
            String direction) {
        categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found with id: " + categoryId));
        List<String> allowedFields = List.of(
                "name", "price", "stock", "createdAt");

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(pageNumbrt, pageSize, sort);

        return productRepository.findByCategory_Id(categoryId, pageable);
    }

    // get by id
    public Product getProductById(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("product not found with id: " + productId));
    }

    // remove
    public void deleteProduct(Long productId) {

        if (productId == null || !productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("product not found with id: " + productId);
        }
        productRepository.deleteById(productId);

    }

    // add
    public Product addProduct(Product product) {
        Category category = categoryRepository.findById(product.getCategory().getId()).orElseThrow(
                () -> new ResourceNotFoundException(
                        "Category not found with id: " + product.getCategory().getId()));

        product.setCategory(category);
        return productRepository.save(product);
    }

    // update
    public Product updateProduct(Long productId, Product product) {
        Product existing = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
        Category category = categoryRepository.findById(product.getCategory().getId())
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Category not found with id: " + product.getCategory().getId()));

        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setCategory(category);
        existing.setStock(product.getStock());
        existing.setPrice(product.getPrice());

        return productRepository.save(existing);
    }

    public Page<Product> searchProducts(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String name,
            Long categoryId,
            int pageNumber,
            int pageSize,
            String sortBy,
            String direction) {

        // Validate price range
        if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException(
                    "Minimum price cannot be greater than maximum price");
        }
        if (categoryId != null) {
            categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Category not found with id: " + categoryId));
        }
        // Validate sorting field
        List<String> allowedFields = List.of(
                "name", "price", "stock", "createdAt");

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }

        Specification<Product> spec = ProductSpecification.build(name, minPrice, maxPrice, categoryId);

        // Pagination and Sorting
        Sort sort = Sort.by(
                Sort.Direction.fromString(direction),
                sortBy);

        Pageable pageable = PageRequest.of(
                pageNumber,
                pageSize,
                sort);

        return productRepository.findAll(spec, pageable);
    }
}
