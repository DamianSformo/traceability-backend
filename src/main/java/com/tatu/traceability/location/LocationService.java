package com.tatu.traceability.location;

import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.location.dto.LocationRequest;
import com.tatu.traceability.location.dto.LocationResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class LocationService {

    private final LocationRepository locationRepository;
    private final ItemRepository itemRepository;

    public LocationService(LocationRepository locationRepository, ItemRepository itemRepository) {
        this.locationRepository = locationRepository;
        this.itemRepository = itemRepository;
    }

    public LocationResponse create(LocationRequest request) {
        Location location = Location.builder()
                .name(request.name().trim())
                .type(request.type() == null ? LocationType.AMBIENT.name() : request.type().name())
                .active(true)
                .build();
        Location saved = locationRepository.save(location);
        return LocationResponse.fromEntity(saved, 0);
    }

    public LocationResponse update(Integer id, LocationRequest request) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + id));
        location.setName(request.name().trim());
        if (request.type() != null) {
            location.setType(request.type().name());
        }
        Location saved = locationRepository.save(location);
        return LocationResponse.fromEntity(saved, itemRepository.countActiveProductsAtLocation(id));
    }

    public LocationResponse findById(Integer id) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + id));
        return LocationResponse.fromEntity(location, itemRepository.countActiveProductsAtLocation(id));
    }

    public List<LocationResponse> listAll() {
        return withProductCounts(locationRepository.findAll());
    }

    public List<LocationResponse> listActive() {
        return withProductCounts(locationRepository.findByActiveTrue());
    }

    private List<LocationResponse> withProductCounts(List<Location> locations) {
        Map<Integer, Long> counts = itemRepository.countActiveProductsByLocation().stream()
                .collect(Collectors.toMap(ItemRepository.LocationProductCount::getLocationId,
                        ItemRepository.LocationProductCount::getProductCount));
        return locations
                .stream()
                .map(location -> LocationResponse.fromEntity(location, counts.getOrDefault(location.getId(), 0L)))
                .collect(Collectors.toList());
    }

    public void delete(Integer id) {
        Location location = locationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + id));
        if (itemRepository.existsByLocationId(id)) {
            throw new ResourceConflictException("Location is assigned to items: " + id);
        }
        locationRepository.delete(location);
        locationRepository.flush();
    }
}
