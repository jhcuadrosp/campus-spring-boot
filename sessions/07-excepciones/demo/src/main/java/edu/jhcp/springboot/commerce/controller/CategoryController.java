package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.dto.CategoryResponse;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import edu.jhcp.springboot.commerce.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@ApiResponse(responseCode = "500", description = "Error interno; usar instance para consultar al soporte",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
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
