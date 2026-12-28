package com.tatu.traceability.event;

import com.tatu.traceability.common.exception.GlobalExceptionHandler;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import com.tatu.traceability.eventitem.EventItemController;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.eventitem.EventItemService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EventControllerImmutabilityTest {
    @Test
    void acceptsAtomicEventCreation() throws Exception {
        var events = mock(EventService.class);
        var atomicEvents = mock(AtomicEventService.class);
        var now = LocalDateTime.of(2026, 1, 1, 10, 0);
        when(atomicEvents.create(any(AtomicEventRequest.class)))
                .thenReturn(new EventResponse(1L, EventItemRole.AJUSTE_POSITIVO, now, null, now));
        var mvc = MockMvcBuilders.standaloneSetup(new EventController(events, atomicEvents))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(post("/api/events/atomic").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"operationKey":"9ef64fd9-4770-4734-a33e-63aa2ffdeaea",
                                 "role":"AJUSTE_POSITIVO","eventDate":"2026-01-01T10:00:00",
                                 "items":[{"itemId":2,"name":"Item","quantity":1}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        verify(atomicEvents).create(any(AtomicEventRequest.class));
        verifyNoInteractions(events);
    }

    @Test
    void rejectsSeparateEventAndMovementCreation() throws Exception {
        var events = mock(EventService.class);
        var atomicEvents = mock(AtomicEventService.class);
        var eventItems = mock(EventItemService.class);
        var mvc = MockMvcBuilders.standaloneSetup(
                        new EventController(events, atomicEvents), new EventItemController(eventItems))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"AJUSTE_POSITIVO\",\"eventDate\":\"2026-01-01T10:00:00\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/event-items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":1,\"itemId\":2,\"name\":\"Item\",\"quantity\":1}"))
                .andExpect(status().isConflict());
        verifyNoInteractions(events, atomicEvents, eventItems);
    }
}
