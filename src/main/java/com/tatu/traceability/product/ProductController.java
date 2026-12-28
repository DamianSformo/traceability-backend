package com.tatu.traceability.product;

import com.tatu.traceability.product.dto.ProductLiteResponse;
import com.tatu.traceability.product.dto.ProductRequest;
import com.tatu.traceability.product.dto.ProductResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Create a new product")
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an existing product by id")
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> update(@PathVariable Integer id, @Valid @RequestBody ProductRequest request) {
        ProductResponse updated = productService.update(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Get a product by id")
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getById(@PathVariable Integer id) {
        ProductResponse resp = productService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List active products")
    @GetMapping
    public ResponseEntity<List<ProductResponse>> list() {
        List<ProductResponse> list = productService.findAll();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "List active products with minimal info")
    @GetMapping("/lite/all")
    public ResponseEntity<List<ProductLiteResponse>> listAllLite() {
        List<ProductLiteResponse> list = productService.listAllLite();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Deactivate (soft-delete) a product by id")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
