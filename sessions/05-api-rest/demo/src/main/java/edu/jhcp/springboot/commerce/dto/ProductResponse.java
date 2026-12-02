package edu.jhcp.springboot.commerce.dto;

// DTO de salida: contrato público, sin anotaciones JPA ni referencias a entidades.
// Los getters determinan las propiedades JSON que recibe el frontend.
public class ProductResponse {
    private final Long id;
    private final String name;
    private final java.math.BigDecimal price;
    private final boolean available;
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
