package edu.jhcp.springboot.commerce.dto;

// DTO de salida: contrato público, sin anotaciones JPA ni referencias a entidades.
// Los getters determinan las propiedades JSON que recibe el frontend.
public class CategoryResponse {
    private final Long id;
    private final String name;

    public CategoryResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
