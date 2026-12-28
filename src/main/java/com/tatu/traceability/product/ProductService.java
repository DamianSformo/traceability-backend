package com.tatu.traceability.product;

import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.category.Category;
import com.tatu.traceability.category.CategoryRepository;
import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.product.dto.ProductLiteResponse;
import com.tatu.traceability.product.dto.ProductRequest;
import com.tatu.traceability.product.dto.ProductResponse;
import com.tatu.traceability.supplier.Supplier;
import com.tatu.traceability.supplier.SupplierRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final CategoryRepository categoryRepository;
    private final BatchRepository batchRepository;
    private final ItemRepository itemRepository;

    public ProductService(ProductRepository productRepository, SupplierRepository supplierRepository, CategoryRepository categoryRepository,
                          BatchRepository batchRepository, ItemRepository itemRepository) {
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.categoryRepository = categoryRepository;
        this.batchRepository = batchRepository;
        this.itemRepository = itemRepository;
    }

    public ProductResponse create(ProductRequest request) {
        String normalizedName = request.name().trim();
        productRepository.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
            throw new com.tatu.traceability.common.exception.ResourceConflictException("Product name already exists: " + normalizedName);
        });
        Product p = Product.builder()
                .name(normalizedName)
                .category(resolveCategory(request.category()))
                .baseUnit(request.baseUnit())
                .active(Boolean.TRUE)
                .suppliers(resolveSuppliers(request.supplierIds()))
                .build();
        Product saved = productRepository.save(p);
        return ProductResponse.fromEntity(saved, true);
    }

    public ProductResponse update(Integer id, ProductRequest request) {
        Product p = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        String normalizedName = request.name().trim();
        productRepository.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new com.tatu.traceability.common.exception.ResourceConflictException("Product name already exists: " + normalizedName);
            }
        });
        boolean unitChangeAllowed = !hasInventoryHistory(p);
        if (p.getBaseUnit() != request.baseUnit() && !unitChangeAllowed) {
            throw new ResourceConflictException("Cannot change unit after batches or items have been created");
        }
        p.setName(normalizedName);
        p.setCategory(resolveCategory(request.category()));
        p.setBaseUnit(request.baseUnit());
        p.setSuppliers(resolveSuppliers(request.supplierIds()));
        Product saved = productRepository.save(p);
        return ProductResponse.fromEntity(saved, unitChangeAllowed);
    }

    private Category resolveCategory(String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return null;
        }

        String normalized = categoryName.trim();
        return categoryRepository.findByNameIgnoreCase(normalized)
                .orElseGet(() -> categoryRepository.save(Category.builder().name(normalized).build()));
    }

    private Set<Supplier> resolveSuppliers(List<Integer> supplierIds) {
        if (supplierIds == null || supplierIds.isEmpty()) {
            return new HashSet<>();
        }

        return supplierIds.stream()
                .filter(java.util.Objects::nonNull)
                .distinct()
                .map(id -> supplierRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    public ProductResponse findById(Integer id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return ProductResponse.fromEntity(p, !hasInventoryHistory(p));
    }

    public List<ProductResponse> findAll() {
        var products = productRepository.findByActiveTrue();
        if (products.isEmpty()) return List.of();
        Set<Integer> productIdsWithHistory = new HashSet<>(batchRepository.findProductIdsWithBatches());
        productIdsWithHistory.addAll(itemRepository.findProductIdsWithItems());
        return products
                .stream()
                .map(product -> ProductResponse.fromEntity(product,
                        !product.isInventoryHistory() && !productIdsWithHistory.contains(product.getId())))
                .collect(Collectors.toList());
    }

    private boolean hasInventoryHistory(Product product) {
        return product.isInventoryHistory() || batchRepository.existsByProductId(product.getId())
                || itemRepository.existsByProductId(product.getId());
    }

    public List<ProductLiteResponse> listAllLite() {
        return productRepository.findByActiveTrue()
                .stream()
                .map(ProductLiteResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public void delete(Integer id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        p.setActive(Boolean.FALSE);
        productRepository.save(p);
    }
}
