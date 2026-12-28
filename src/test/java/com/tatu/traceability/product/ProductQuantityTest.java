package com.tatu.traceability.product;

import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.category.CategoryRepository;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.product.dto.ProductRequest;
import com.tatu.traceability.supplier.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductQuantityTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final BatchRepository batches = mock(BatchRepository.class);
    private final ItemRepository items = mock(ItemRepository.class);
    private final ProductService service = new ProductService(
            products, mock(SupplierRepository.class), mock(CategoryRepository.class), batches, items);
    private final Product product = Product.builder().id(1).name("Producto").baseUnit(BaseUnit.G).build();

    @BeforeEach
    void setUp() {
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(products.findByNameIgnoreCase("Producto")).thenReturn(Optional.of(product));
        when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void rejectsChangingUnitsWhenABatchOrItemExists() {
        var request = new ProductRequest("Producto", null, BaseUnit.KG, List.of());
        when(batches.existsByProductId(1)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.update(1, request));
        when(batches.existsByProductId(1)).thenReturn(false);
        when(items.existsByProductId(1)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.update(1, request));
        assertEquals(BaseUnit.G, product.getBaseUnit());
        verify(products, never()).save(any());
    }

    @Test
    void allowsChangingUnitBeforeInventoryExists() {
        var result = service.update(1, new ProductRequest("Producto", null, BaseUnit.KG, List.of()));
        assertEquals(BaseUnit.KG, result.baseUnit());
        assertTrue(result.unitChangeAllowed());
    }

    @Test
    void allowsOtherEditsWhenInventoryExists() {
        when(items.existsByProductId(1)).thenReturn(true);
        var result = service.update(1, new ProductRequest("Renombrado", null, BaseUnit.G, List.of()));
        assertEquals("Renombrado", result.name());
        assertFalse(result.unitChangeAllowed());
    }

    @Test
    void retainsTheLockAfterInventoryIsReassigned() {
        product.setInventoryHistory(true);
        var request = new ProductRequest("Producto", null, BaseUnit.KG, List.of());
        assertThrows(ResourceConflictException.class, () -> service.update(1, request));
    }

    @Test
    void listsWhetherEachProductHasBatchesOrItems() {
        var second = Product.builder().id(2).name("Segundo").baseUnit(BaseUnit.KG).build();
        var third = Product.builder().id(3).name("Tercero").baseUnit(BaseUnit.L).build();
        var fourth = Product.builder().id(4).name("Cuarto").baseUnit(BaseUnit.G).inventoryHistory(true).build();
        when(products.findByActiveTrue()).thenReturn(List.of(product, second, third, fourth));
        when(batches.findProductIdsWithBatches()).thenReturn(List.of(1));
        when(items.findProductIdsWithItems()).thenReturn(List.of(2));
        var result = service.findAll();
        assertFalse(result.get(0).unitChangeAllowed());
        assertFalse(result.get(1).unitChangeAllowed());
        assertTrue(result.get(2).unitChangeAllowed());
        assertFalse(result.get(3).unitChangeAllowed());
    }
}
