package edu.jhcp.springboot.commerce.service;

import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.dto.ProductResponse;
import edu.jhcp.springboot.commerce.dto.CategoryResponse;
import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.entity.Product;
import edu.jhcp.springboot.commerce.repository.CategoryRepository;
import edu.jhcp.springboot.commerce.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import edu.jhcp.springboot.commerce.exception.ResourceNotFoundException;
import edu.jhcp.springboot.commerce.exception.BusinessConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true) // Lecturas por defecto; no es una barrera de seguridad.
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<ProductResponse> findProducts(Long categoryId) {
        if (categoryId == null) {
            return toResponses(productRepository.findAll(Sort.by("id")));
        }
        return toResponses(productRepository.findByCategory_IdOrderByIdAsc(categoryId));
    }

    public ProductResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    private Product findEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
    }

    public List<ProductResponse> findAvailableProducts() {
        return toResponses(productRepository.findAvailableProducts());
    }

    public List<ProductResponse> findProductsWithMaxPrice(BigDecimal maxPrice) {
        return toResponses(productRepository.findProductsWithMaxPrice(maxPrice));
    }

    @Transactional // Una transacción de escritura abarca toda esta operación.
    public ProductResponse create(ProductRequest request) {
        Category category = findCategory(request.getCategoryId());
        // Transformación manual DTO -> entidad. No confiamos en una categoría enviada como objeto.
        Product product = new Product(request.getName().trim(), request.getPrice(),
                request.getAvailable(), category);
        // id es null: es un producto nuevo y MySQL genera su identificador.
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        // Primero comprobamos que exista: un PUT sobre ID inexistente no crea otra fila.
        Product product = findEntity(id);
        Category category = findCategory(request.getCategoryId());
        // Sustituimos TODOS los campos editables, conservando el ID de la URL.
        product.setName(request.getName().trim());
        product.setPrice(request.getPrice());
        product.setAvailable(request.getAvailable());
        product.setCategory(category);
        // La entidad ya está administrada; Hibernate detecta sus cambios al confirmar.
        // save queda explícito para comparar el CRUD; no significa INSERT en todos los casos.
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = findEntity(id);
        // Regla de esta sesión: primero desactivar, luego eliminar.
        // throw interrumpe el flujo; delete no se ejecuta cuando hay conflicto.
        if (product.isAvailable()) {
            throw new BusinessConflictException(
                    "Antes de eliminar el producto, cambia available a false mediante PUT.");
        }
        productRepository.delete(product);
        // No hay cascade REMOVE: eliminar un producto no elimina su categoría.
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
    }


    // Conversión dentro de la transacción: ninguna entidad sale hacia el controller.
    private ProductResponse toResponse(Product product) {
        Category category = product.getCategory();
        CategoryResponse categoryResponse = new CategoryResponse(category.getId(), category.getName());
        return new ProductResponse(product.getId(), product.getName(), product.getPrice(),
                product.isAvailable(), categoryResponse);
    }

    private List<ProductResponse> toResponses(List<Product> products) {
        List<ProductResponse> responses = new java.util.ArrayList<>();
        for (Product product : products) {
            responses.add(toResponse(product));
        }
        return responses;
    }
}
