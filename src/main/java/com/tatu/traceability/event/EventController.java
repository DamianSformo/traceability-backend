package com.tatu.traceability.event;

import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import com.tatu.traceability.common.exception.ResourceConflictException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@SecurityRequirement(name = "bearerAuth")
public class EventController {

    private final EventService eventService;
    private final AtomicEventService atomicEventService;

    public EventController(EventService eventService, AtomicEventService atomicEventService) {
        this.eventService = eventService;
        this.atomicEventService = atomicEventService;
    }

    @Operation(summary = "Create an event and apply all its items atomically")
    @PostMapping("/atomic")
    public ResponseEntity<EventResponse> createAtomic(@Valid @RequestBody AtomicEventRequest request) {
        return ResponseEntity.ok(atomicEventService.create(request));
    }

    @Operation(summary = "Create a new event", deprecated = true,
            description = "Create the event and its movements together using POST /api/events/atomic.")
    @PostMapping
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
        throw new ResourceConflictException("Create events and movements together using POST /api/events/atomic");
    }

    @Operation(summary = "Update an existing event by id", deprecated = true,
            description = "Events are immutable. Existing events return 409; create a correcting event instead.")
    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        EventResponse updated = eventService.update(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Get an event by id")
    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getById(@PathVariable Long id) {
        EventResponse resp = eventService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List events")
    @GetMapping
    public ResponseEntity<List<EventResponse>> list() {
        List<EventResponse> list = eventService.findAll();
        return ResponseEntity.ok(list);
    }

    @Operation(summary = "Delete an event by id", deprecated = true,
            description = "Events are immutable. Existing events return 409; create a correcting event instead.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
