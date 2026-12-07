package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.dto.CategoryResponse;
import edu.jhcp.springboot.commerce.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@Tag(name = "Categorías", description = "Categorías disponibles para asociar productos")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    @Operation(summary = "Listar categorías", description = "Consultar estos IDs antes de crear o editar un producto.")
    @ApiResponse(responseCode = "200", description = "Lista de categorías", useReturnTypeSchema = true)
    public List<CategoryResponse> findAll() {
        return categoryService.findAll();
    }
}
