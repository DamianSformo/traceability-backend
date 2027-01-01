package com.tatu.traceability.category;

import com.tatu.traceability.category.dto.CategoryLiteResponse;
import com.tatu.traceability.category.dto.CategoryRequest;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.product.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;

    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public CategoryLiteResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new ResourceConflictException("A category with this name already exists");
        }
        return CategoryLiteResponse.fromEntity(categoryRepository.save(Category.builder().name(name).build()));
    }

    public CategoryLiteResponse update(Integer id, CategoryRequest request) {
        Category category = findById(id);
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResourceConflictException("A category with this name already exists");
                });
        category.setName(name);
        return CategoryLiteResponse.fromEntity(categoryRepository.save(category));
    }

    public void delete(Integer id) {
        Category category = findById(id);
        if (productRepository.existsByCategory_Id(id)) {
            throw new ResourceConflictException("Category is associated with products");
        }
        categoryRepository.delete(category);
    }

    private Category findById(Integer id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    public List<CategoryLiteResponse> listAllLite() {
        return categoryRepository.findAll()
                .stream()
                .map(CategoryLiteResponse::fromEntity)
                .collect(Collectors.toList());
    }
}
