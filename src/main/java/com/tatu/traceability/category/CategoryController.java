package com.tatu.traceability.category;

import com.tatu.traceability.category.dto.CategoryLiteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@SecurityRequirement(name = "bearerAuth")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "List categories with minimal info")
    @GetMapping("/lite/all")
    public ResponseEntity<List<CategoryLiteResponse>> listAllLite() {
        List<CategoryLiteResponse> list = categoryService.listAllLite();
        return ResponseEntity.ok(list);
    }
}
