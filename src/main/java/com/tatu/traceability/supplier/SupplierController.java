package com.tatu.traceability.supplier;

import com.tatu.traceability.supplier.dto.SupplierLiteResponse;
import com.tatu.traceability.supplier.dto.SupplierRequest;
import com.tatu.traceability.supplier.dto.SupplierResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@SecurityRequirement(name = "bearerAuth")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Operation(summary = "List suppliers")
    @GetMapping
    public ResponseEntity<List<SupplierResponse>> list() {
        return ResponseEntity.ok(supplierService.findAll());
    }

    @Operation(summary = "List suppliers with minimal info")
    @GetMapping("/lite/all")
    public ResponseEntity<List<SupplierLiteResponse>> listAllLite() {
        List<SupplierLiteResponse> list = supplierService.listAllLite();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Create a new supplier")
    @PostMapping
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.create(request));
    }

    @Operation(summary = "Update an existing supplier")
    @PutMapping("/{id}")
    public ResponseEntity<SupplierResponse> update(
            @PathVariable Integer id,
            @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(supplierService.update(id, request));
    }

    @Operation(summary = "Delete a supplier")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
