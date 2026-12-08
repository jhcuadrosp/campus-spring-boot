package edu.jhcp.springboot.commerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// DTO de salida: contrato público, sin anotaciones JPA ni referencias a entidades.
// Los getters determinan las propiedades JSON que recibe el frontend.
@Schema(description = "Producto publicado por la API, con su categoría anidada")
public class ProductResponse {
    @Schema(description = "ID generado por MySQL; el ejemplo no garantiza que ese producto exista", example = "7")
    private final Long id;
    @Schema(description = "Nombre comercial", example = "Cámara web")
    private final String name;
    @Schema(description = "Precio del producto", example = "99.90")
    private final java.math.BigDecimal price;
    @Schema(description = "Indica si el producto está disponible", example = "true")
    private final boolean available;
    // La salida usa CategoryResponse; la entrada recibe solamente categoryId.
    @Schema(description = "Categoría del producto; no se expone la entidad JPA")
    private final CategoryResponse category;

    public ProductResponse(Long id, String name, java.math.BigDecimal price,
                           boolean available, CategoryResponse category) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.available = available;
        this.category = category;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public java.math.BigDecimal getPrice() { return price; }
    public boolean isAvailable() { return available; }
    public CategoryResponse getCategory() { return category; }
}
