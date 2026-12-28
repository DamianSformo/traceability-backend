package com.tatu.traceability.location;

import com.tatu.traceability.location.dto.LocationRequest;
import com.tatu.traceability.location.dto.LocationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/locations")
@SecurityRequirement(name = "bearerAuth")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @Operation(summary = "Create a new location")
    @PostMapping
    public ResponseEntity<LocationResponse> create(@Valid @RequestBody LocationRequest request) {
        LocationResponse created = locationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an existing location by id")
    @PutMapping("/{id}")
    public ResponseEntity<LocationResponse> update(@PathVariable Integer id, @Valid @RequestBody LocationRequest request) {
        LocationResponse updated = locationService.update(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Get a location by id")
    @GetMapping("/{id}")
    public ResponseEntity<LocationResponse> getById(@PathVariable Integer id) {
        LocationResponse resp = locationService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List all locations")
    @GetMapping
    public ResponseEntity<List<LocationResponse>> listAll() {
        List<LocationResponse> list = locationService.listAll();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "List all active locations")
    @GetMapping("/active")
    public ResponseEntity<List<LocationResponse>> listActive() {
        List<LocationResponse> list = locationService.listActive();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Delete a location by id")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        locationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
