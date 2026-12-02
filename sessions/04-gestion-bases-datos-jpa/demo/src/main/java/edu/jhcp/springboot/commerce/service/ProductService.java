package edu.jhcp.springboot.commerce.service;

import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.entity.Product;
import edu.jhcp.springboot.commerce.repository.CategoryRepository;
import edu.jhcp.springboot.commerce.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

    public List<Product> findProducts(Long categoryId) {
        if (categoryId == null) {
            return productRepository.findAll(Sort.by("id"));
        }
        return productRepository.findByCategory_IdOrderByIdAsc(categoryId);
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    public List<Product> findAvailableProducts() {
        return productRepository.findAvailableProducts();
    }

    public List<Product> findProductsWithMaxPrice(BigDecimal maxPrice) {
        return productRepository.findProductsWithMaxPrice(maxPrice);
    }

    @Transactional // Una transacción de escritura abarca toda esta operación.
    public Product create(ProductRequest request) {
        validateRequest(request);
        Category category = findCategory(request.getCategoryId());
        // Transformación manual DTO -> entidad. No confiamos en una categoría enviada como objeto.
        Product product = new Product(request.getName().trim(), request.getPrice(),
                request.getAvailable(), category);
        // id es null: es un producto nuevo y MySQL genera su identificador.
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        validateRequest(request);
        // Primero comprobamos que exista: un PUT sobre ID inexistente no crea otra fila.
        Product product = findById(id);
        Category category = findCategory(request.getCategoryId());
        // Sustituimos TODOS los campos editables, conservando el ID de la URL.
        product.setName(request.getName().trim());
        product.setPrice(request.getPrice());
        product.setAvailable(request.getAvailable());
        product.setCategory(category);
        // La entidad ya está administrada; Hibernate detecta sus cambios al confirmar.
        // save queda explícito para comparar el CRUD; no significa INSERT en todos los casos.
        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findById(id);
        productRepository.delete(product);
        // No hay cascade REMOVE: eliminar un producto no elimina su categoría.
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }

    private void validateRequest(ProductRequest request) {
        // Comprobaciones explícitas para esta sesión; Bean Validation se estudiará después.
        if (request == null || request.getName() == null || request.getName().isBlank()
                || request.getName().trim().length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre obligatorio, máximo 120 caracteres");
        }
        BigDecimal price = request.getPrice();
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("99999999.99")) > 0
                || price.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Precio obligatorio entre 0 y 99999999.99, con máximo dos decimales");
        }
        if (request.getAvailable() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disponibilidad obligatoria");
        }
        if (request.getCategoryId() == null || request.getCategoryId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId debe ser positivo");
        }
    }
}
