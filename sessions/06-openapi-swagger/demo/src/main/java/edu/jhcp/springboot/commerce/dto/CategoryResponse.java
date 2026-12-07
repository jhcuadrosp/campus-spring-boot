package edu.jhcp.springboot.commerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// DTO de salida: contrato público, sin anotaciones JPA ni referencias a entidades.
// Los getters determinan las propiedades JSON que recibe el frontend.
@Schema(description = "Datos públicos de una categoría")
public class CategoryResponse {
    @Schema(description = "Identificador de la categoría", example = "1")
    private final Long id;
    @Schema(description = "Nombre de la categoría", example = "Periféricos")
    private final String name;

    public CategoryResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
