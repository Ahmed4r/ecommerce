package com.example.ecommerce.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.ecommerce.dto.ApiDtos.CategoryResponse;
import com.example.ecommerce.dto.ApiResponseMapper;
import com.example.ecommerce.entity.Category;
import com.example.ecommerce.service.CategoryService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/v1/category")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/getAllCategory")
    public ResponseEntity<List<CategoryResponse>> getAllCategory() {
        return ResponseEntity.ok(categoryService.getAllCategories().stream()
                .map(ApiResponseMapper::toResponse)
                .toList());
    }

    @PostMapping("/addCategory")
    public ResponseEntity<CategoryResponse> addCategory(@Valid @RequestBody Category entity) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseMapper.toResponse(categoryService.addCategory(entity)));
    }

    @DeleteMapping("/deleteCategory/{categoryId}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long categoryId) {
        categoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/getCategoryById/{id}")
    public ResponseEntity<CategoryResponse> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(categoryService.getCategoryById(id)));
    }

    @PutMapping("/updateCategory/{id}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @RequestBody Category category) {
        return ResponseEntity.ok(ApiResponseMapper.toResponse(categoryService.updateCategory(id, category)));

    }

}
