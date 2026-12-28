package com.tatu.traceability.event;

import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public EventResponse create(EventRequest request) {
        Event e = Event.builder()
                .role(request.role())
                .eventDate(request.eventDate())
                .description(request.description())
                .build();
        Event saved = eventRepository.save(e);
        return EventResponse.fromEntity(saved);
    }

    public EventResponse update(Long id, EventRequest request) {
        eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        throw new ResourceConflictException("Events cannot be modified; record a new event instead");
    }

    public EventResponse findById(Long id) {
        Event e = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        return EventResponse.fromEntity(e);
    }

    public List<EventResponse> findAll() {
        return eventRepository.findAll()
                .stream()
                .map(EventResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public void delete(Long id) {
        eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        throw new ResourceConflictException("Events cannot be deleted; record a new event instead");
    }
}
