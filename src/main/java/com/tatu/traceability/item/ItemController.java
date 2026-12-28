package com.tatu.traceability.item;

import com.tatu.traceability.item.dto.ItemDetailResponse;
import com.tatu.traceability.item.dto.ItemRequest;
import com.tatu.traceability.item.dto.ItemResponse;
import com.tatu.traceability.item.dto.ItemLiteResponse;
import com.tatu.traceability.item.dto.ItemSummaryResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/items")
@SecurityRequirement(name = "bearerAuth")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @Operation(summary = "Create a new item")
    @PostMapping
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody ItemRequest request) {
        ItemResponse created = itemService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an existing item by id",
            description = "Quantities and location cannot be changed directly; record an event instead.")
    @PutMapping("/{id}")
    public ResponseEntity<ItemResponse> update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        ItemResponse updated = itemService.update(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Get an item by id")
    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getById(@PathVariable Long id) {
        ItemResponse resp = itemService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "Get detailed information for an item including batch, product and events")
    @GetMapping("/{id}/detail")
    public ResponseEntity<ItemDetailResponse> getDetailById(@PathVariable Long id) {
        ItemDetailResponse resp = itemService.findDetailById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List items by product")
    @GetMapping("/by-product/{productId}")
    public ResponseEntity<List<ItemResponse>> listByProduct(@PathVariable Integer productId) {
        List<ItemResponse> list = itemService.findByProductId(productId);
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "List items by batch")
    @GetMapping("/by-batch/{batchId}")
    public ResponseEntity<List<ItemResponse>> listByBatch(@PathVariable Integer batchId) {
        List<ItemResponse> list = itemService.findByBatchId(batchId);
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Deactivate (soft-delete) an item by id")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        itemService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "List all items with minimal info (name, qr code, expiration date, location)")
    @GetMapping("/lite/all")
    public ResponseEntity<List<ItemLiteResponse>> listAllLite() {
        List<ItemLiteResponse> list = itemService.listAllLite();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Get items summary for dashboard")
    @GetMapping("/summary")
    public ResponseEntity<ItemSummaryResponse> summary() {
        ItemSummaryResponse response = itemService.getSummary();
        return ResponseEntity.ok(response);
    }
}
