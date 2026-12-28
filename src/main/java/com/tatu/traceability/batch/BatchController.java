package com.tatu.traceability.batch;

import com.tatu.traceability.batch.dto.BatchRequest;
import com.tatu.traceability.batch.dto.BatchLiteResponse;
import com.tatu.traceability.batch.dto.BatchResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/batches")
@SecurityRequirement(name = "bearerAuth")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @Operation(summary = "Create a new batch")
    @PostMapping
    public ResponseEntity<BatchResponse> create(@Valid @RequestBody BatchRequest request) {
        BatchResponse created = batchService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an existing batch by id")
    @PutMapping("/{id}")
    public ResponseEntity<BatchResponse> update(@PathVariable Integer id, @Valid @RequestBody BatchRequest request) {
        BatchResponse updated = batchService.update(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Get a batch by id")
    @GetMapping("/{id}")
    public ResponseEntity<BatchResponse> getById(@PathVariable Integer id) {
        BatchResponse resp = batchService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List active batches")
    @GetMapping
    public ResponseEntity<List<BatchResponse>> list() {
        List<BatchResponse> list = batchService.findAll();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "List batches with minimal info")
    @GetMapping("/lite/all")
    public ResponseEntity<List<BatchLiteResponse>> listAllLite() {
        List<BatchLiteResponse> list = batchService.listAllLite();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Deactivate (soft-delete) a batch and its items")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        batchService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
