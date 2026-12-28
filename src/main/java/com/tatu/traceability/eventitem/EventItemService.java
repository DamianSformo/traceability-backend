package com.tatu.traceability.eventitem;

import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.eventitem.dto.EventItemResponse;
import com.tatu.traceability.eventitem.dto.TransformationOutputRequest;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.location.LocationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
public class EventItemService {

    private final EventItemRepository eventItemRepository;
    private final EventRepository eventRepository;
    private final ItemRepository itemRepository;
    private final LocationRepository locationRepository;

    public EventItemService(EventItemRepository eventItemRepository, EventRepository eventRepository,
                            ItemRepository itemRepository, LocationRepository locationRepository) {
        this.eventItemRepository = eventItemRepository;
        this.eventRepository = eventRepository;
        this.itemRepository = itemRepository;
        this.locationRepository = locationRepository;
    }

    public EventItemResponse create(EventItemRequest request) {
        var event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + request.eventId()));
        var item = itemRepository.findActiveByIdForUpdate(request.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + request.itemId()));

        java.math.BigDecimal quantity = request.quantity();
        var baseUnit = item.getProduct().getBaseUnit();
        baseUnit.validateQuantity(quantity);
        boolean locationChangeEvent = event.getRole() == EventItemRole.CAMBIO_UBICACION;
        boolean createsOutputItem = event.getRole() == EventItemRole.CREACION_ITEM;
        boolean itemDetailsLocked = event.getRole() == EventItemRole.CONSUMO ||
                event.getRole() == EventItemRole.DESCARTE ||
                event.getRole() == EventItemRole.AJUSTE_POSITIVO ||
                event.getRole() == EventItemRole.AJUSTE_NEGATIVO ||
                event.getRole() == EventItemRole.CREACION_ITEM;
        boolean locationChangeForbidden = itemDetailsLocked || event.getRole() == EventItemRole.TRANSFORMACION;
        TransformationOutputRequest transformationOutput = request.transformationOutput();
        String outputName = null;
        boolean createOutputItem = false;
        if (createsOutputItem) {
            boolean hasSourceItems = !eventItemRepository.findByEventId(event.getId()).isEmpty();
            if (transformationOutput == null) {
                if (!hasSourceItems) {
                    throw new IllegalArgumentException("The primary item-creation association must create an output item");
                }
            } else {
                if (hasSourceItems) {
                    throw new IllegalArgumentException("The output item can only be created from the primary association");
                }
                outputName = transformationOutput.name() == null ? null : transformationOutput.name().trim();
                if (outputName == null || outputName.isBlank() || outputName.length() > 150) {
                    throw new IllegalArgumentException("Output item name must contain between 1 and 150 characters");
                }
                if (transformationOutput.quantity() == null || transformationOutput.quantity().signum() <= 0) {
                    throw new IllegalArgumentException("Output quantity must be greater than zero");
                }
                baseUnit.validateQuantity(transformationOutput.quantity());
                createOutputItem = true;
            }
        } else if (transformationOutput != null) {
            throw new IllegalArgumentException("An output item is only valid for an item-creation event");
        }
        if (quantity.signum() < 0 ||
                (locationChangeEvent ? quantity.signum() != 0 : quantity.signum() <= 0)) {
            throw new IllegalArgumentException(locationChangeEvent
                    ? "Quantity must be zero for a location change"
                    : "Quantity must be greater than zero");
        }
        if (locationChangeEvent && !Boolean.TRUE.equals(request.changeLocation())) {
            throw new IllegalArgumentException("A location change event must update the item location");
        }
        if (locationChangeEvent && !eventItemRepository.findByEventId(event.getId()).isEmpty()) {
            throw new IllegalArgumentException("A location change event can contain only one item");
        }
        String updatedName = request.name() != null ? request.name().trim() : null;
        if (updatedName == null || updatedName.isBlank()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        if ((itemDetailsLocked || locationChangeEvent) &&
                (!Objects.equals(request.name(), item.getName()) ||
                        (!locationChangeEvent && request.expirationDate() != null) ||
                        (itemDetailsLocked && Boolean.TRUE.equals(request.changeLocation())))) {
            throw new IllegalArgumentException("This event type cannot change the requested item details");
        }
        if (event.getRole() == EventItemRole.TRANSFORMACION && Boolean.TRUE.equals(request.changeLocation())) {
            throw new IllegalArgumentException("Transformation events cannot change item location");
        }

        java.math.BigDecimal before = item.getCurrentQuantity();
        java.math.BigDecimal after;
        Integer locationBeforeId = null;
        String locationBeforeName = null;
        Integer locationAfterId = null;
        String locationAfterName = null;

        if (locationChangeEvent) {
            after = before;
        } else if (event.getRole() == EventItemRole.CREACION || event.getRole() == EventItemRole.AJUSTE_POSITIVO) {
            after = before.add(quantity);
        } else {
            if (quantity.compareTo(before) > 0) {
                throw new IllegalArgumentException("Quantity exceeds remaining item quantity");
            }
            after = before.subtract(quantity);
        }

        if (after.compareTo(java.math.BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Item quantity cannot be negative");
        }

        item.setCurrentQuantity(after);
        if (!itemDetailsLocked && !locationChangeEvent) {
            item.setName(updatedName);
        }
        if (request.expirationDate() != null) {
            item.setExpirationDate(request.expirationDate());
        }
        if (!locationChangeForbidden && Boolean.TRUE.equals(request.changeLocation())) {
            var location = request.locationId() == null
                    ? null
                    : locationRepository.findById(request.locationId())
                            .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + request.locationId()));
            if (locationChangeEvent && Objects.equals(
                    item.getLocation() == null ? null : item.getLocation().getId(),
                    request.locationId())) {
                throw new IllegalArgumentException("The selected location is already assigned to this item");
            }
            var oldLocation = item.getLocation();
            if (!Objects.equals(oldLocation == null ? null : oldLocation.getId(),
                    location == null ? null : location.getId())) {
                locationBeforeId = oldLocation == null ? null : oldLocation.getId();
                locationBeforeName = oldLocation == null ? null : oldLocation.getName();
                locationAfterId = location == null ? null : location.getId();
                locationAfterName = location == null ? null : location.getName();
            }
            item.setLocation(location);
        }
        itemRepository.save(item);

        com.tatu.traceability.eventitem.EventItem ei = com.tatu.traceability.eventitem.EventItem.builder()
                .event(event)
                .item(item)
                .name(updatedName)
                .quantity(quantity)
                .quantityBefore(before)
                .quantityAfter(after)
                .locationBeforeId(locationBeforeId)
                .locationBeforeName(locationBeforeName)
                .locationAfterId(locationAfterId)
                .locationAfterName(locationAfterName)
                .build();

        com.tatu.traceability.eventitem.EventItem saved = eventItemRepository.save(ei);

        if (createOutputItem) {
            var outputLocation = transformationOutput.locationId() == null
                    ? null
                    : locationRepository.findById(transformationOutput.locationId())
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Location not found with id: " + transformationOutput.locationId()));
            Item outputItem = Item.builder()
                    .name(outputName)
                    .product(item.getProduct())
                    .batch(item.getBatch())
                    .initialQuantity(transformationOutput.quantity())
                    .currentQuantity(transformationOutput.quantity())
                    .location(outputLocation)
                    .createdDate(event.getEventDate())
                    .expirationDate(transformationOutput.expirationDate())
                    .build();
            Item savedOutputItem = itemRepository.save(outputItem);
            com.tatu.traceability.eventitem.EventItem outputEventItem = com.tatu.traceability.eventitem.EventItem.builder()
                    .event(event)
                    .item(savedOutputItem)
                    .name(outputName)
                    .quantity(transformationOutput.quantity())
                    .quantityBefore(java.math.BigDecimal.ZERO)
                    .quantityAfter(transformationOutput.quantity())
                    .locationAfterId(outputLocation == null ? null : outputLocation.getId())
                    .locationAfterName(outputLocation == null ? null : outputLocation.getName())
                    .build();
            eventItemRepository.save(outputEventItem);
        }

        return EventItemResponse.fromEntity(saved);
    }

    public EventItemResponse findById(Long id) {
        com.tatu.traceability.eventitem.EventItem ei = eventItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EventItem not found with id: " + id));
        return EventItemResponse.fromEntity(ei);
    }

    public List<EventItemResponse> findByEventId(Long eventId) {
        return eventItemRepository.findByEventId(eventId)
                .stream()
                .map(EventItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<EventItemResponse> findByItemId(Long itemId) {
        return eventItemRepository.findByItemId(itemId)
                .stream()
                .map(EventItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public void delete(Long id) {
        eventItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EventItem not found with id: " + id));
        throw new ResourceConflictException("Event items cannot be deleted; record a new event instead");
    }
}
