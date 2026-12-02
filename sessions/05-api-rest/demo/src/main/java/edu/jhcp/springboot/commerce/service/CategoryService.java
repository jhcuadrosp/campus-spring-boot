package edu.jhcp.springboot.commerce.service;

import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.dto.CategoryResponse;
import edu.jhcp.springboot.commerce.repository.CategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        List<CategoryResponse> responses = new java.util.ArrayList<>();
        for (Category category : categoryRepository.findAll(Sort.by("id"))) {
            responses.add(new CategoryResponse(category.getId(), category.getName()));
        }
        return responses;
    }
}
