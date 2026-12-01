package com.example.ecommerce.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.ecommerce.dto.ApiDtos.ProductResponse;
import com.example.ecommerce.dto.ApiResponseMapper;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.service.ProductService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Get all products
    @GetMapping
    public ResponseEntity<Page<ProductResponse>> getAllProducts(
            @PositiveOrZero @RequestParam(defaultValue = "0") int pageNumber,
            @Positive @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction

    ) {
        return ResponseEntity.ok(productService.getAllProduct(
                pageNumber, pageSize, sortBy, direction).map(ApiResponseMapper::toResponse));
    }

    // get products by category
    // GET
    // /api/v1/products/category/1?pageNumber=0&pageSize=10&sortBy=price&direction=ASC

    @GetMapping("/category/{categoryId}")

    public ResponseEntity<Page<ProductResponse>> getProductsByCategory(
            @PathVariable Long categoryId,
            @PositiveOrZero @RequestParam(defaultValue = "0") int pageNumber,
            @Positive @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction

    ) {
        return ResponseEntity.ok(productService.getProductsByCategory(
                categoryId,
                pageNumber, pageSize, sortBy, direction).map(ApiResponseMapper::toResponse));
    }

    // Search and filter products
    @GetMapping("/search")
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @PositiveOrZero @RequestParam(defaultValue = "0") int pageNumber,
            @Positive @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return ResponseEntity.ok(productService.searchProducts(
                minPrice, maxPrice, name, categoryId, pageNumber, pageSize, sortBy, direction)
                .map(ApiResponseMapper::toResponse));
    }

    // Get product by ID
    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(productService.getProductById(productId)));
    }

    // Add product
    @PostMapping
    public ResponseEntity<ProductResponse> addProduct(@Valid @RequestBody Product product) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseMapper.toResponse(productService.addProduct(product)));
    }

    // Update product
    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long productId,
            @Valid @RequestBody Product product) {

        return ResponseEntity.ok(ApiResponseMapper.toResponse(productService.updateProduct(productId, product)));
    }

    // Delete product
    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long productId) {
        productService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }
}
