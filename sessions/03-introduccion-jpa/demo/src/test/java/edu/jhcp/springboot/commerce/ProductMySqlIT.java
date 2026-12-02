package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.net.URI;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.beans.factory.annotation.Value;
import static org.junit.jupiter.api.Assertions.*;

// Solo se ejecuta con -Pmysql-it. Requiere MySQL real con los scripts de la sesión.
// No modifica filas. Los IDs 1..6 y categorías 1..3 pertenecen a los datos semilla.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductMySqlIT {
    @Autowired
    private ProductRepository repository;

    @Value("${local.server.port}")
    private int port;

    @Test
    void mapsProductAndItsCategoryFromMySql() {
        var product = repository.findById(1L).orElseThrow();
        assertEquals("Teclado", product.getName());
        assertEquals(1L, product.getCategory().getId());
        assertEquals("Periféricos", product.getCategory().getName());
    }

    @Test
    void filtersThroughTheForeignKey() {
        var products = repository.findByCategory_IdOrderByIdAsc(2L);
        assertFalse(products.isEmpty());
        assertTrue(products.stream().allMatch(product -> product.getCategory().getId().equals(2L)));
        assertTrue(products.stream().anyMatch(product -> product.getId().equals(3L)));
    }

    @Test
    void servesStoredProductOverHttp() throws Exception {
        var response = get("/api/products/1");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"category\""));
        assertTrue(response.body().contains("Teclado"));
    }

    @Test
    void distinguishesMissingProductFromEmptyCategory() throws Exception {
        assertEquals(404, get("/api/products/9223372036854775807").statusCode());
        var response = get("/api/products?categoryId=9223372036854775807");
        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
    }

    @Test
    void jpqlReturnsOnlyAvailableProducts() throws Exception {
        var products = repository.findAvailableProducts();
        assertFalse(products.isEmpty());
        assertTrue(products.stream().allMatch(product -> product.isAvailable()));
        assertTrue(products.stream().anyMatch(product -> product.getId().equals(1L)));
        assertFalse(products.stream().anyMatch(product -> product.getId().equals(2L)));
        var response = get("/api/products/available");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Teclado"));
        assertFalse(response.body().contains("Mouse"));
    }

    @Test
    void nativeQueryIncludesTheExactPriceBoundaryAndMapsCategory() throws Exception {
        var products = repository.findProductsWithMaxPrice(new BigDecimal("89.90"));
        assertFalse(products.isEmpty());
        assertTrue(products.stream().allMatch(product -> product.getPrice().compareTo(new BigDecimal("89.90")) <= 0));
        var keyboard = products.stream().filter(product -> product.getId().equals(1L)).findFirst().orElseThrow();
        assertEquals(1L, keyboard.getCategory().getId());
        var response = get("/api/products/by-price?maxPrice=89.90");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Teclado"));
        assertFalse(response.body().contains("Parlante"));
    }

    @Test
    void nativeQueryReturnsAnEmptyListBelowAllSeedPrices() throws Exception {
        assertTrue(repository.findProductsWithMaxPrice(BigDecimal.ZERO).isEmpty());
        var response = get("/api/products/by-price?maxPrice=0");
        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
    }

    private HttpResponse<String> get(String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
