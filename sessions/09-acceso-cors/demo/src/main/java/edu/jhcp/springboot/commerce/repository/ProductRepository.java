package edu.jhcp.springboot.commerce.repository;

import edu.jhcp.springboot.commerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

// Spring Data crea la implementación y la registra como bean.
// Product es la entidad; Long es el tipo de su identificador.
//Spring Data JPA: Nos permite definir repositorios como ProductRepository sin escribir su implementación.
//JPA: Define el estándar de persistencia: entidades, identificadores, relaciones y operacione
//Hibernate: Implementa JPA: interpreta el mapeo de las entidades, genera SQL y reconstruye objetos con los resultados.
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByCategory_Id(Long categoryId);

    // category.id es una propiedad anidada. El guion bajo separa ambos niveles.
    List<Product> findByCategory_IdOrderByIdAsc(Long categoryId);

    // JPQL usa el nombre de la entidad Product y sus atributos Java, no la tabla products.
    // Hibernate transforma esta consulta en SQL para MySQL.
    @Query("SELECT p FROM Product p WHERE p.available = true ORDER BY p.id")
    List<Product> findAvailableProducts();

    // SQL nativo usa tablas y columnas reales. Incluimos todas las columnas de Product.
    // @Param conecta el argumento con :maxPrice; no concatenamos valores en el SQL.
    @Query(value = "SELECT p.id, p.name, p.price, p.available, p.category_id "
            + "FROM products p WHERE p.price <= :maxPrice ORDER BY p.id", nativeQuery = true)
    List<Product> findProductsWithMaxPrice(@Param("maxPrice") BigDecimal maxPrice);
}
