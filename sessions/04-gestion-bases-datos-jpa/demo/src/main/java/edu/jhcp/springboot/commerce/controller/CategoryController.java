package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    public List<Category> findAll() {
        return categoryService.findAll();
    }
}
