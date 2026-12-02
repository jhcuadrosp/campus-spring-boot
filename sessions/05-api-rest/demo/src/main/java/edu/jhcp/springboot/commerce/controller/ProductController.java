package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.dto.ProductResponse;
import jakarta.validation.Valid;
import edu.jhcp.springboot.commerce.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductResponse> findProducts(@RequestParam(name = "categoryId", required = false) Long categoryId) {
        return productService.findProducts(categoryId);
    }

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable("id") Long id) {
        return productService.findById(id);
    }

    @GetMapping("/available")
    public List<ProductResponse> findAvailableProducts() {
        return productService.findAvailableProducts();
    }

    @GetMapping("/by-price")
    public List<ProductResponse> findProductsWithMaxPrice(@RequestParam("maxPrice") BigDecimal maxPrice) {
        return productService.findProductsWithMaxPrice(maxPrice);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        // @RequestBody convierte el JSON en el DTO. El servicio decide cómo persistirlo.
        ProductResponse created = productService.create(request);
        // 201 Created y Location indican dónde consultar el recurso recién creado.
        return ResponseEntity.created(URI.create("/api/products/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable("id") Long id, @Valid @RequestBody ProductRequest request) {
        // URL: qué producto. Body: todos sus nuevos datos editables.
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build(); // 204 no lleva JSON.
    }
}
