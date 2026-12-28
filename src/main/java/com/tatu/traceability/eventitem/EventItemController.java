package com.tatu.traceability.eventitem;

import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.eventitem.dto.EventItemResponse;
import com.tatu.traceability.common.exception.ResourceConflictException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/event-items")
@SecurityRequirement(name = "bearerAuth")
public class EventItemController {

    private final EventItemService eventItemService;

    public EventItemController(EventItemService eventItemService) {
        this.eventItemService = eventItemService;
    }

    @Operation(summary = "Create a new event-item record", deprecated = true,
            description = "Create the event and its movements together using POST /api/events/atomic.")
    @PostMapping
    public ResponseEntity<EventItemResponse> create(@Valid @RequestBody EventItemRequest request) {
        throw new ResourceConflictException("Create events and movements together using POST /api/events/atomic");
    }

    @Operation(summary = "Get an event-item by id")
    @GetMapping("/{id}")
    public ResponseEntity<EventItemResponse> getById(@PathVariable Long id) {
        EventItemResponse resp = eventItemService.findById(id);
        return ResponseEntity.ok(resp);
    }

    @Operation(summary = "List event-items by event id")
    @GetMapping("/by-event/{eventId}")
    public ResponseEntity<List<EventItemResponse>> listByEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventItemService.findByEventId(eventId));
    }

    @Operation(summary = "List event-items by item id")
    @GetMapping("/by-item/{itemId}")
    public ResponseEntity<List<EventItemResponse>> listByItem(@PathVariable Long itemId) {
        return ResponseEntity.ok(eventItemService.findByItemId(itemId));
    }

    @Operation(summary = "Delete an event-item by id", deprecated = true,
            description = "Event items are immutable. Existing records return 409; create a correcting event instead.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventItemService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
