package com.tatu.traceability.batch;

import com.tatu.traceability.batch.dto.BatchRequest;
import com.tatu.traceability.batch.dto.BatchLiteResponse;
import com.tatu.traceability.batch.dto.BatchResponse;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.supplier.SupplierRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class BatchService {

    private final BatchRepository batchRepository;
    private final com.tatu.traceability.product.ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final ItemRepository itemRepository;

    public BatchService(BatchRepository batchRepository, com.tatu.traceability.product.ProductRepository productRepository, SupplierRepository supplierRepository, ItemRepository itemRepository) {
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.itemRepository = itemRepository;
    }

    public BatchResponse create(BatchRequest request) {
        validatePrice(request.price());
        var product = productRepository.findByIdForUpdate(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.productId()));
        product.getBaseUnit().validateQuantity(request.originalQuantity());
        if (request.originalQuantity().signum() <= 0) {
            throw new IllegalArgumentException("Batch quantity must be greater than zero");
        }
        var supplier = request.supplierId() != null
                ? supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.supplierId()))
                : null;

        Batch b = Batch.builder()
                .product(product)
                .intakeDate(request.intakeDate())
                .originalQuantity(request.originalQuantity())
                .supplier(supplier)
                .price(request.price())
                .originalExpirationDate(request.originalExpirationDate())
                .build();
        product.setInventoryHistory(true);
        Batch saved = batchRepository.save(b);
        return BatchResponse.fromEntity(saved, itemRepository.findByBatchId(saved.getId()));
    }

    public BatchResponse update(Integer id, BatchRequest request) {
        validatePrice(request.price());
        var product = productRepository.findByIdForUpdate(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.productId()));
        Batch b = batchRepository.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id: " + id));
        var items = itemRepository.findByBatchIdForUpdate(id);
        if (!items.isEmpty()) {
            throw new ResourceConflictException("Batch cannot be modified after items have been created");
        }
        product.getBaseUnit().validateQuantity(request.originalQuantity());
        if (request.originalQuantity().signum() <= 0) {
            throw new IllegalArgumentException("Batch quantity must be greater than zero");
        }
        var supplier = request.supplierId() != null
                ? supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.supplierId()))
                : null;

        product.setInventoryHistory(true);
        b.setProduct(product);
        b.setIntakeDate(request.intakeDate());
        b.setOriginalQuantity(request.originalQuantity());
        b.setSupplier(supplier);
        b.setPrice(request.price());
        b.setOriginalExpirationDate(request.originalExpirationDate());
        Batch saved = batchRepository.save(b);
        return BatchResponse.fromEntity(saved, items);
    }

    private void validatePrice(BigDecimal price) {
        if (price != null && price.scale() > 2) {
            throw new IllegalArgumentException("Price must have at most 2 decimal places");
        }
    }

    public BatchResponse findById(Integer id) {
        Batch b = batchRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id: " + id));
        return BatchResponse.fromEntity(b, itemRepository.findByBatchId(b.getId()));
    }

    public List<BatchResponse> findAll() {
        return batchRepository.findAllByActiveTrue()
                .stream()
                .map(batch -> BatchResponse.fromEntity(batch, itemRepository.findByBatchId(batch.getId())))
                .collect(Collectors.toList());
    }

    public List<BatchLiteResponse> listAllLite() {
        return batchRepository.findAllWithSupplierAndProduct()
                .stream()
                .map(batch -> BatchLiteResponse.fromEntity(batch, itemRepository.countByBatchId(batch.getId()),
                        itemRepository.findByBatchId(batch.getId())))
                .collect(Collectors.toList());
    }

    public void delete(Integer id) {
        Batch b = batchRepository.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id: " + id));
        var items = itemRepository.findByBatchIdForUpdate(id);
        if (items.stream().anyMatch(item -> Boolean.TRUE.equals(item.getActive()) && item.getCurrentQuantity().signum() > 0)) {
            throw new ResourceConflictException("A batch with active stock cannot be deactivated; record stock removal events first");
        }
        items.forEach(item -> item.setActive(false));
        itemRepository.saveAll(items);
        b.setActive(false);
        batchRepository.save(b);
    }
}
