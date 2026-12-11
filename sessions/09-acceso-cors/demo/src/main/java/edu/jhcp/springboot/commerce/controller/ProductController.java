package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.dto.ProductResponse;
import edu.jhcp.springboot.commerce.dto.ValidationProblemDetail;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import edu.jhcp.springboot.commerce.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@ApiResponse(responseCode = "500", description = "Error interno; usar instance para consultar al soporte",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@RestController
@RequestMapping("/api/products")
// @Tag agrupa en Swagger UI; @RequestMapping sigue definiendo la ruta real.
@Tag(name = "Productos", description = "Consulta y CRUD del catálogo de Commerce API")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "Listar productos", description = "Devuelve todos los productos o filtra por categoría. "
            + "Una categoría sin coincidencias devuelve 200 y una lista vacía; no un 404.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de productos", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "categoryId no es un número entero",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<ProductResponse> findProducts(
            @Parameter(description = "ID de categoría. Omitir para consultar todos los productos.", example = "2")
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return productService.findProducts(categoryId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un producto", description = "Busca el producto por su identificador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto encontrado", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "El ID no es un número entero",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "El producto no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ProductResponse findById(
            @Parameter(description = "Identificador del producto", example = "1")
            @PathVariable("id") Long id) {
        return productService.findById(id);
    }

    @GetMapping("/available")
    @Operation(summary = "Listar productos disponibles", description = "Incluye solo productos con available=true.")
    @ApiResponse(responseCode = "200", description = "Lista de disponibles, posiblemente vacía",
            useReturnTypeSchema = true)
    public List<ProductResponse> findAvailableProducts() {
        return productService.findAvailableProducts();
    }

    @GetMapping("/by-price")
    @Operation(summary = "Filtrar por precio máximo", description = "Devuelve productos con precio menor o igual "
            + "al máximo. No combina este filtro con categoría o disponibilidad.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de productos que cumplen el máximo",
                useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Falta maxPrice o no es numérico",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<ProductResponse> findProductsWithMaxPrice(
            @Parameter(description = "Precio máximo inclusivo. Un valor negativo produce una lista vacía.",
                    example = "100")
            @RequestParam("maxPrice") BigDecimal maxPrice) {
        return productService.findProductsWithMaxPrice(maxPrice);
    }

    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @Operation(summary = "Crear un producto", description = "Recibe los cuatro campos editables y una categoría "
            + "existente. MySQL asigna el ID; repetir POST puede crear otro producto.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "201", description = "Producto creado", useReturnTypeSchema = true,
                headers = @Header(name = "Location", description = "Ruta para consultar el producto creado",
                        schema = @Schema(type = "string", example = "/api/products/7"))),
        @ApiResponse(responseCode = "400", description = "JSON inválido o campos que incumplen la validación",
                content = @Content(mediaType = "application/problem+json",
                        schema = @Schema(implementation = ValidationProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "La categoría indicada no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "415", description = "Formato del cuerpo no soportado",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    // @ApiResponse describe 201; ResponseEntity.created es quien realmente lo produce.
    // @RequestBody es de Spring MVC, no la anotación homónima de OpenAPI.
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        // @RequestBody convierte el JSON en el DTO. El servicio decide cómo persistirlo.
        ProductResponse created = productService.create(request);
        // 201 Created y Location indican dónde consultar el recurso recién creado.
        return ResponseEntity.created(URI.create("/api/products/" + created.getId())).body(created);
    }

    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un producto", description = "Sustituye todos los campos editables, conserva "
            + "el ID y exige una categoría existente. No crea un producto si el ID no existe.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "200", description = "Producto actualizado", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "ID no numérico, JSON inválido o datos incompletos",
                content = @Content(mediaType = "application/problem+json",
                        schema = @Schema(implementation = ValidationProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "El producto o la categoría no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "415", description = "Formato del cuerpo no soportado",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ProductResponse update(
            @Parameter(description = "ID del producto que se actualizará", example = "7")
            @PathVariable("id") Long id, @Valid @RequestBody ProductRequest request) {
        // URL: qué producto. Body: todos sus nuevos datos editables.
        return productService.update(id, request);
    }

    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un producto", description = "Elimina el producto, conserva su categoría "
            + "y no devuelve JSON. Antes debes marcar available=false mediante PUT; si sigue disponible, "
            + "responde 409. Repetir la eliminación del mismo ID devuelve 404.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        // Aquí content vacío sí significa ausencia de cuerpo en la respuesta 204.
        @ApiResponse(responseCode = "204", description = "Producto eliminado", content = @Content),
        @ApiResponse(responseCode = "409", description = "El producto todavía está disponible",
                content = @Content(mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "400", description = "El ID no es un número entero",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "El producto no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID de un producto propio de práctica que se desea eliminar", example = "7")
            @PathVariable("id") Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build(); // 204 no lleva JSON.
    }
}
