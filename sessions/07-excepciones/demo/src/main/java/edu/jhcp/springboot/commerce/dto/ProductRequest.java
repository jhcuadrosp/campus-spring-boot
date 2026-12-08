package edu.jhcp.springboot.commerce.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

// DTO = Data Transfer Object: transporta la entrada HTTP, no representa una tabla.
// Sin @Entity ni @Service. No incluye id: el cliente no elige la identidad del producto.
@Schema(description = "Datos completos para crear o actualizar un producto. No incluye ID.")
public class ProductRequest {
    // @Schema documenta; @NotBlank y @Size validan cuando Spring procesa @Valid.
    @Schema(description = "Nombre comercial; no admite solo espacios", example = "Cámara web")
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    private String name;
    @Schema(description = "Precio no negativo, con hasta ocho enteros y dos decimales", example = "99.90")
    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Precio: máximo 8 enteros y 2 decimales")
    private BigDecimal price;
    // Boolean permite distinguir "false" de un campo omitido (null).
    @Schema(description = "Disponibilidad del producto. false también es un valor válido", example = "true")
    @NotNull(message = "La disponibilidad es obligatoria")
    private Boolean available;
    // Recibimos solo el ID; el servicio buscará una Category existente.
    @Schema(description = "ID positivo de una categoría existente; consultar GET /api/categories", example = "1")
    @NotNull(message = "La categoría es obligatoria")
    @Positive(message = "El ID de categoría debe ser positivo")
    private Long categoryId;

    public ProductRequest() {
        // El convertidor JSON puede crear el objeto y completar sus propiedades.
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Boolean getAvailable() { return available; }
    public void setAvailable(Boolean available) { this.available = available; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
}
