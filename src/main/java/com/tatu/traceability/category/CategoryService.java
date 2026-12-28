package com.tatu.traceability.category;

import com.tatu.traceability.category.dto.CategoryLiteResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryLiteResponse> listAllLite() {
        return categoryRepository.findAll()
                .stream()
                .map(CategoryLiteResponse::fromEntity)
                .collect(Collectors.toList());
    }
}
