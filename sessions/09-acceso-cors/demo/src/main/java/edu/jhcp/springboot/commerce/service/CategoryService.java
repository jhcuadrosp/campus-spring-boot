package edu.jhcp.springboot.commerce.service;

import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.dto.*;
import edu.jhcp.springboot.commerce.repository.*;
import edu.jhcp.springboot.commerce.exception.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categories;
    private final ProductRepository products;
    public CategoryService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }
    public List<CategoryResponse> findAll() {
        return categories.findAll(Sort.by("id")).stream().map(this::response).toList();
    }
    public CategoryResponse findById(Long id) { return response(findEntity(id)); }
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        return response(categories.save(new Category(request.name().trim())));
    }
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findEntity(id);
        category.setName(request.name().trim());
        return response(categories.save(category));
    }
    @Transactional
    public void delete(Long id) {
        Category category = findEntity(id);
        if (products.existsByCategory_Id(id)) {
            throw new BusinessConflictException("La categoría tiene productos asociados. Reasígnalos antes de eliminarla.");
        }
        // flush permite detectar la FK dentro de esta operación; nunca hay cascada.
        categories.delete(category);
        categories.flush();
    }
    private Category findEntity(Long id) {
        return categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
    }
    private CategoryResponse response(Category category) { return new CategoryResponse(category.getId(), category.getName()); }
}
