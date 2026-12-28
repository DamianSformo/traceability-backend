package com.tatu.traceability.item;

import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.batch.BatchAllocation;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.Event;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.eventitem.EventItem;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.item.dto.ItemDetailResponse;
import com.tatu.traceability.item.dto.ItemRequest;
import com.tatu.traceability.item.dto.ItemResponse;
import com.tatu.traceability.item.dto.ItemLiteResponse;
import com.tatu.traceability.item.dto.ItemSummaryResponse;
import com.tatu.traceability.location.LocationRepository;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.time.LocalDate;
import java.util.stream.Collectors;

@Service
@Transactional
public class ItemService {

    private final ItemRepository itemRepository;
    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;
    private final EventRepository eventRepository;
    private final EventItemRepository eventItemRepository;

    public ItemService(ItemRepository itemRepository,
                       ProductRepository productRepository,
                       BatchRepository batchRepository,
                       LocationRepository locationRepository,
                       EventRepository eventRepository,
                       EventItemRepository eventItemRepository) {
        this.itemRepository = itemRepository;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.locationRepository = locationRepository;
        this.eventRepository = eventRepository;
        this.eventItemRepository = eventItemRepository;
    }

    public ItemResponse create(ItemRequest request) {
        var product = productRepository.findByIdForUpdate(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.productId()));
        product.getBaseUnit().validateQuantity(request.initialQuantity());
        product.getBaseUnit().validateQuantity(request.currentQuantity());
        com.tatu.traceability.batch.Batch batch = null;
        if (request.batchId() != null) {
            batch = batchRepository.findActiveByIdForUpdate(request.batchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id: " + request.batchId()));
            if (!Objects.equals(batch.getProduct().getId(), product.getId())) {
                throw new IllegalArgumentException("Item product must match batch product");
            }
            if (request.initialQuantity().signum() <= 0 ||
                    request.currentQuantity().compareTo(request.initialQuantity()) != 0) {
                throw new IllegalArgumentException("A batch item must start with its positive allocated quantity");
            }
            var remaining = BatchAllocation.remaining(batch, itemRepository.findByBatchIdForUpdate(batch.getId()));
            if (request.initialQuantity().compareTo(remaining) > 0) {
                throw new ResourceConflictException("Quantity exceeds the remaining batch allocation");
            }
        }
        com.tatu.traceability.location.Location location = null;
        if (request.locationId() != null) {
            location = locationRepository.findById(request.locationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + request.locationId()));
        }
        com.tatu.traceability.item.Item it = com.tatu.traceability.item.Item.builder()
                .name(request.name())
                .product(product)
                .batch(batch)
                .initialQuantity(request.initialQuantity())
                .batchAllocationQuantity(batch == null ? java.math.BigDecimal.ZERO : request.initialQuantity())
                .currentQuantity(request.currentQuantity())
                .location(location)
                .createdDate(request.createdDate())
                .expirationDate(request.expirationDate())
                .build();
        product.setInventoryHistory(true);
        com.tatu.traceability.item.Item saved = itemRepository.save(it);
        if (batch != null) {
            Event event = eventRepository.save(Event.builder()
                    .role(EventItemRole.CREACION)
                    .eventDate(request.createdDate())
                    .description("Creación desde lote")
                    .build());
            eventItemRepository.save(EventItem.builder()
                    .event(event)
                    .item(saved)
                    .name(saved.getName())
                    .quantity(saved.getInitialQuantity())
                    .quantityBefore(java.math.BigDecimal.ZERO)
                    .quantityAfter(saved.getInitialQuantity())
                    .locationAfterId(location == null ? null : location.getId())
                    .locationAfterName(location == null ? null : location.getName())
                    .build());
        }
        return ItemResponse.fromEntity(saved);
    }

    public ItemResponse update(Long id, ItemRequest request) {
        var product = productRepository.findByIdForUpdate(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.productId()));
        com.tatu.traceability.item.Item it = itemRepository.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
        Integer existingBatchId = it.getBatch() == null ? null : it.getBatch().getId();
        if (!Objects.equals(existingBatchId, request.batchId()) ||
                !Objects.equals(it.getProduct().getId(), request.productId())) {
            throw new ResourceConflictException("An item's product and batch cannot be changed");
        }
        if (it.getInitialQuantity().compareTo(request.initialQuantity()) != 0 ||
                it.getCurrentQuantity().compareTo(request.currentQuantity()) != 0) {
            throw new ResourceConflictException("Item quantities cannot be changed directly; record a new event instead");
        }
        Integer existingLocationId = it.getLocation() == null ? null : it.getLocation().getId();
        if (!Objects.equals(existingLocationId, request.locationId())) {
            throw new ResourceConflictException("Item location cannot be changed directly; record a new event instead");
        }
        product.getBaseUnit().validateQuantity(request.initialQuantity());
        product.getBaseUnit().validateQuantity(request.currentQuantity());
        com.tatu.traceability.batch.Batch batch = null;
        if (request.batchId() != null) {
            batch = batchRepository.findByIdAndActiveTrue(request.batchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id: " + request.batchId()));
        }
        com.tatu.traceability.location.Location location = null;
        if (request.locationId() != null) {
            location = locationRepository.findById(request.locationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + request.locationId()));
        }
        product.setInventoryHistory(true);
        it.setName(request.name());
        it.setProduct(product);
        it.setBatch(batch);
        it.setInitialQuantity(request.initialQuantity());
        it.setCurrentQuantity(request.currentQuantity());
        it.setLocation(location);
        it.setCreatedDate(request.createdDate());
        it.setExpirationDate(request.expirationDate());
        com.tatu.traceability.item.Item saved = itemRepository.save(it);
        return ItemResponse.fromEntity(saved);
    }

    public ItemResponse findById(Long id) {
        com.tatu.traceability.item.Item it = itemRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
        return ItemResponse.fromEntity(it);
    }

    public ItemDetailResponse findDetailById(Long id) {
        com.tatu.traceability.item.Item it = itemRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
        var events = eventItemRepository.findByItemId(id);
        return ItemDetailResponse.fromEntity(it, events);
    }

    public List<ItemResponse> findByProductId(Integer productId) {
        return itemRepository.findByProductIdAndActiveTrue(productId)
                .stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ItemResponse> findByBatchId(Integer batchId) {
        return itemRepository.findByBatchIdAndActiveTrue(batchId)
                .stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public void delete(Long id) {
        com.tatu.traceability.item.Item it = itemRepository.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
        if (it.getCurrentQuantity().signum() > 0) {
            throw new ResourceConflictException("An item with stock cannot be deactivated; record a stock removal event first");
        }
        it.setActive(false);
        itemRepository.save(it);
    }

    public List<ItemLiteResponse> listAllLite() {
        return itemRepository.findAllByActiveTrue()
                .stream()
                .filter(item -> item.getCurrentQuantity() != null && item.getCurrentQuantity().signum() > 0)
                .map(ItemLiteResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public ItemSummaryResponse getSummary() {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(7);

        List<Item> activeItems = itemRepository.findAllByActiveTrue()
                .stream()
                .filter(item -> item.getCurrentQuantity() != null && item.getCurrentQuantity().signum() > 0)
                .toList();
        long activeProducts = activeItems.size();
        long expiringSoonProducts = activeItems.stream()
                .filter(item -> item.getExpirationDate() != null)
                .filter(item -> !item.getExpirationDate().isBefore(today))
                .filter(item -> !item.getExpirationDate().isAfter(limit))
                .count();
        long expiredProducts = activeItems.stream()
                .filter(item -> item.getExpirationDate() != null)
                .filter(item -> item.getExpirationDate().isBefore(today))
                .count();

        return new ItemSummaryResponse(activeProducts, expiringSoonProducts, expiredProducts);
    }
}
