package com.tatu.traceability.supplier;

import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.supplier.dto.SupplierLiteResponse;
import com.tatu.traceability.supplier.dto.SupplierRequest;
import com.tatu.traceability.supplier.dto.SupplierResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;

    public SupplierService(SupplierRepository supplierRepository,
                           ProductRepository productRepository,
                           BatchRepository batchRepository) {
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
    }

    public List<SupplierResponse> findAll() {
        return supplierRepository.findAll()
                .stream()
                .map(SupplierResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<SupplierLiteResponse> listAllLite() {
        return supplierRepository.findAll()
                .stream()
                .map(SupplierLiteResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public SupplierResponse create(SupplierRequest request) {
        String name = request.name().trim();
        supplierRepository.findByNameIgnoreCase(name)
                .ifPresent(existing -> {
                    throw new ResourceConflictException("A supplier with this name already exists");
                });
        Supplier supplier = Supplier.builder()
                .name(name)
                .web(trimToNull(request.web()))
                .phone(trimToNull(request.phone()))
                .address(trimToNull(request.address()))
                .build();
        return SupplierResponse.fromEntity(supplierRepository.save(supplier));
    }

    public SupplierResponse update(Integer id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
        String name = request.name().trim();
        supplierRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResourceConflictException("A supplier with this name already exists");
                });

        supplier.setName(name);
        supplier.setWeb(trimToNull(request.web()));
        supplier.setPhone(trimToNull(request.phone()));
        supplier.setAddress(trimToNull(request.address()));
        return SupplierResponse.fromEntity(supplierRepository.save(supplier));
    }

    public void delete(Integer id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
        if (productRepository.existsBySuppliers_Id(id) || batchRepository.existsBySupplier_Id(id)) {
            throw new ResourceConflictException("Supplier is associated with products or batches");
        }
        supplierRepository.delete(supplier);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
