package com.tatu.traceability.supplier;

import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.supplier.dto.SupplierRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupplierServiceTest {
    @Test
    void createsSupplierWithTrimmedFields() {
        var supplierRepository = mock(SupplierRepository.class);
        var service = new SupplierService(supplierRepository, mock(ProductRepository.class), mock(BatchRepository.class));
        when(supplierRepository.findByNameIgnoreCase("Nuevo")).thenReturn(Optional.empty());
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new SupplierRequest(" Nuevo ", " https://example.com ", " ", " Calle 1 "));

        assertEquals("Nuevo", result.name());
        assertEquals("https://example.com", result.web());
        assertEquals(null, result.phone());
        assertEquals("Calle 1", result.address());
        verify(supplierRepository).save(any(Supplier.class));
    }

    @Test
    void rejectsDuplicateSupplierName() {
        var supplierRepository = mock(SupplierRepository.class);
        var service = new SupplierService(supplierRepository, mock(ProductRepository.class), mock(BatchRepository.class));
        when(supplierRepository.findByNameIgnoreCase("NORTE"))
                .thenReturn(Optional.of(Supplier.builder().id(1).name("Norte").build()));

        assertThrows(ResourceConflictException.class,
                () -> service.create(new SupplierRequest(" NORTE ", null, null, null)));
        verify(supplierRepository, never()).save(any(Supplier.class));
    }

    @Test
    void updatesSupplierAndTrimsOptionalFields() {
        var supplierRepository = mock(SupplierRepository.class);
        var productRepository = mock(ProductRepository.class);
        var batchRepository = mock(BatchRepository.class);
        var service = new SupplierService(supplierRepository, productRepository, batchRepository);
        var supplier = Supplier.builder().id(1).name("Norte").build();
        when(supplierRepository.findById(1)).thenReturn(Optional.of(supplier));
        when(supplierRepository.findByNameIgnoreCase("Nuevo")).thenReturn(Optional.empty());
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(1, new SupplierRequest(" Nuevo ", " https://norte.example ", " ", " Calle 1 "));

        assertEquals("Nuevo", result.name());
        assertEquals("https://norte.example", result.web());
        assertEquals(null, result.phone());
        assertEquals("Calle 1", result.address());
    }

    @Test
    void doesNotDeleteSupplierAssociatedWithProductsOrBatches() {
        var supplierRepository = mock(SupplierRepository.class);
        var productRepository = mock(ProductRepository.class);
        var batchRepository = mock(BatchRepository.class);
        var service = new SupplierService(supplierRepository, productRepository, batchRepository);
        when(supplierRepository.findById(1)).thenReturn(Optional.of(Supplier.builder().id(1).build()));
        when(productRepository.existsBySuppliers_Id(1)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.delete(1));
        verify(supplierRepository, never()).delete(any(Supplier.class));
    }
}
