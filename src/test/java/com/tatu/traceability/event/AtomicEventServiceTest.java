package com.tatu.traceability.event;

import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.dto.AtomicEventItemRequest;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.eventitem.EventItemService;
import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.item.ItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AtomicEventServiceTest {
    @Test
    void replaysTheResponseAndRejectsChangedPayloadWithoutApplyingAgain() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        var events = mock(EventService.class);
        var links = mock(EventItemService.class);
        var items = mock(ItemRepository.class);
        var hash = new AtomicReference<String>();
        var responseJson = new AtomicReference<String>();
        when(jdbc.update(anyString(), any(Object[].class))).thenAnswer(invocation -> {
            var args = (Object[]) invocation.getRawArguments()[1];
            if (invocation.<String>getArgument(0).startsWith("INSERT")) {
                hash.compareAndSet(null, (String) args[1]);
            } else {
                responseJson.set((String) args[0]);
            }
            return 1;
        });
        when(jdbc.queryForObject(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(invocation -> {
            var row = mock(ResultSet.class);
            when(row.getString(1)).thenReturn(hash.get());
            when(row.getString(2)).thenReturn(responseJson.get());
            RowMapper<?> mapper = invocation.getArgument(1);
            return mapper.mapRow(row, 0);
        });
        var service = new AtomicEventService(jdbc, JsonMapper.builder().build(), events, links, items);
        var date = LocalDateTime.of(2026, 12, 15, 10, 0);
        var request = new AtomicEventRequest(UUID.randomUUID(), EventItemRole.CONSUMO, date, null, List.of(
                new AtomicEventItemRequest(2L, "B", BigDecimal.ONE, null, false, null, null),
                new AtomicEventItemRequest(1L, "A", BigDecimal.ONE, null, false, null, null)));
        var response = new EventResponse(7L, EventItemRole.CONSUMO, date, null, date);
        when(events.create(any(EventRequest.class))).thenReturn(response);
        when(items.findActiveByIdForUpdate(anyLong())).thenReturn(Optional.of(Item.builder().build()));

        assertEquals(response, service.create(request));
        assertEquals(response, service.create(request));
        assertThrows(ResourceConflictException.class, () -> service.create(new AtomicEventRequest(
                request.operationKey(), request.role(), date, "different", request.items())));
        verify(events, times(1)).create(any(EventRequest.class));
        verify(links, times(2)).create(any(EventItemRequest.class));
        var order = inOrder(items);
        order.verify(items).findActiveByIdForUpdate(1L);
        order.verify(items).findActiveByIdForUpdate(2L);
    }

    @Test
    void rejectsDuplicateItemsBeforeCreatingTheEvent() {
        var jdbc = mock(JdbcTemplate.class);
        var events = mock(EventService.class);
        var links = mock(EventItemService.class);
        var items = mock(ItemRepository.class);
        var json = JsonMapper.builder().build();
        var service = new AtomicEventService(jdbc, json, events, links, items);
        var entry = new AtomicEventItemRequest(1L, "A", BigDecimal.ONE, null, false, null, null);
        var request = new AtomicEventRequest(UUID.randomUUID(), EventItemRole.CONSUMO,
                LocalDateTime.now(), null, List.of(entry, entry));
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        when(jdbc.queryForObject(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(invocation -> {
            var row = mock(ResultSet.class);
            var digest = java.security.MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(request));
            when(row.getString(1)).thenReturn(java.util.HexFormat.of().formatHex(digest));
            RowMapper<?> mapper = invocation.getArgument(1);
            return mapper.mapRow(row, 0);
        });
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verifyNoInteractions(events, links, items);
    }
}
