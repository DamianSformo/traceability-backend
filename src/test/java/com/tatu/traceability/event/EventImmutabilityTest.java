package com.tatu.traceability.event;

import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.eventitem.EventItem;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemService;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.location.LocationRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventImmutabilityTest {
    @Test
    void rejectsChangingOrDeletingExistingEvents() {
        var events = mock(EventRepository.class);
        var service = new EventService(events);
        when(events.findById(1L)).thenReturn(Optional.of(Event.builder().id(1L).build()));

        assertThrows(ResourceConflictException.class, () -> service.update(1L, mock(EventRequest.class)));
        assertThrows(ResourceConflictException.class, () -> service.delete(1L));
        verify(events, never()).save(any());
        verify(events, never()).delete(any());
    }

    @Test
    void rejectsDeletingExistingEventItems() {
        var eventItems = mock(EventItemRepository.class);
        var service = new EventItemService(eventItems, mock(EventRepository.class),
                mock(ItemRepository.class), mock(LocationRepository.class));
        when(eventItems.findById(1L)).thenReturn(Optional.of(EventItem.builder().id(1L).build()));

        assertThrows(ResourceConflictException.class, () -> service.delete(1L));
        verify(eventItems, never()).delete(any());
    }

    @Test
    void reportsMissingRecordsAsNotFound() {
        var events = mock(EventRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var eventService = new EventService(events);
        var eventItemService = new EventItemService(eventItems, events,
                mock(ItemRepository.class), mock(LocationRepository.class));

        assertThrows(ResourceNotFoundException.class, () -> eventService.update(1L, mock(EventRequest.class)));
        assertThrows(ResourceNotFoundException.class, () -> eventService.delete(1L));
        assertThrows(ResourceNotFoundException.class, () -> eventItemService.delete(1L));
    }
}
