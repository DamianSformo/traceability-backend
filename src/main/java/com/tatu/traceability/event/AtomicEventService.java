package com.tatu.traceability.event;

import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import com.tatu.traceability.eventitem.EventItemService;
import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.item.ItemRepository;
import jakarta.transaction.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;

@Service
public class AtomicEventService {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final EventService events;
    private final EventItemService eventItems;
    private final ItemRepository items;

    public AtomicEventService(JdbcTemplate jdbc, JsonMapper json, EventService events,
                              EventItemService eventItems, ItemRepository items) {
        this.jdbc = jdbc;
        this.json = json;
        this.events = events;
        this.eventItems = eventItems;
        this.items = items;
    }

    @Transactional
    public EventResponse create(AtomicEventRequest request) {
        String key = request.operationKey().toString();
        String hash = fingerprint(request);
        jdbc.update("""
                INSERT INTO event_operation (operation_key, request_hash)
                VALUES (?, ?) ON DUPLICATE KEY UPDATE operation_key = operation_key
                """, key, hash);
        var operation = jdbc.queryForObject("""
                SELECT request_hash, response_json FROM event_operation
                WHERE operation_key = ? FOR UPDATE
                """, (rs, row) -> new Operation(rs.getString(1), rs.getString(2)), key);
        if (operation == null) throw new IllegalStateException("Event operation not found after insert");
        if (!operation.hash().equals(hash)) {
            throw new ResourceConflictException("Operation key already used with different event data");
        }
        if (operation.response() != null) {
            return json.readValue(operation.response(), EventResponse.class);
        }

        var ids = request.items().stream().map(item -> item.itemId()).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("An item cannot occur more than once in an event");
        }
        ids.stream().sorted().forEach(id -> items.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id)));

        var event = events.create(new EventRequest(request.role(), request.eventDate(), request.description()));
        for (var item : request.items()) {
            eventItems.create(new EventItemRequest(event.id(), item.itemId(), item.name(), item.quantity(),
                    item.expirationDate(), item.changeLocation(), item.locationId(), item.transformationOutput()));
        }
        jdbc.update("UPDATE event_operation SET response_json = ? WHERE operation_key = ?",
                json.writeValueAsString(event), key);
        return event;
    }

    private String fingerprint(AtomicEventRequest request) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(json.writeValueAsBytes(request)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private record Operation(String hash, String response) {}
}
