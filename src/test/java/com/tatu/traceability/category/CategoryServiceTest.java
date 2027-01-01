package com.tatu.traceability.category;

import com.tatu.traceability.category.dto.CategoryRequest;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.product.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceTest {
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final CategoryService service = new CategoryService(categories, products);

    @Test
    void rejectsDuplicateCategoryName() {
        when(categories.findByNameIgnoreCase("CARNES"))
                .thenReturn(Optional.of(Category.builder().id(1).name("Carnes").build()));

        assertThrows(ResourceConflictException.class, () -> service.create(new CategoryRequest(" CARNES ")));
        verify(categories, never()).save(any(Category.class));
    }

    @Test
    void doesNotDeleteCategoryAssociatedWithProducts() {
        when(categories.findById(1)).thenReturn(Optional.of(Category.builder().id(1).build()));
        when(products.existsByCategory_Id(1)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.delete(1));
        verify(categories, never()).delete(any(Category.class));
    }
}
