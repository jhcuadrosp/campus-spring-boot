package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.repository.ProductRepository;
import edu.jhcp.springboot.commerce.service.ProductService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

// Optativo: mvn -Pmysql-it verify. Requiere scripts en commerce_s03.
// Crea registros propios y elimina solo sus IDs. Nunca borra la tabla ni los datos semilla.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductCrudMySqlIT {
    @Autowired private ProductRepository repository;
    @Autowired private ProductService service;
    @Autowired private PlatformTransactionManager transactionManager;
    @Value("${local.server.port}") private int port;
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final List<Long> createdIds = new ArrayList<>();

    @AfterEach
    void removeOnlyTestProducts() {
        for (Long id : createdIds) {
            if (repository.existsById(id)) {
                repository.deleteById(id);
            }
        }
    }

    private String body(String name, String price, boolean available, long categoryId) {
        return "{\"name\":\"" + name + "\",\"price\":" + price
                + ",\"available\":" + available + ",\"categoryId\":" + categoryId + "}";
    }

    private long createOwnProduct() throws Exception {
        var response = send("POST", "/api/products", body("Producto de prueba S07", "90.50", true, 1));
        assertEquals(201, response.statusCode(), response.body());
        long id = mapper.readTree(response.body()).get("id").asLong();
        createdIds.add(id);
        assertEquals("/api/products/" + id, response.headers().firstValue("Location").orElseThrow());
        assertTrue(repository.existsById(id)); // POST ya confirmó su transacción.
        return id;
    }

    @Test
    void completesCreateReadUpdateDeleteThroughHttp() throws Exception {
        long id = createOwnProduct();
        var read = send("GET", "/api/products/" + id, null);
        assertEquals(200, read.statusCode());
        assertEquals("Producto de prueba S07", mapper.readTree(read.body()).get("name").asText());

        var update = send("PUT", "/api/products/" + id, body("Producto actualizado S07", "125.00", false, 2));
        assertEquals(200, update.statusCode(), update.body());
        JsonNode updated = mapper.readTree(update.body());
        assertEquals(id, updated.get("id").asLong());
        assertFalse(updated.get("available").asBoolean());
        assertEquals(2L, updated.get("category").get("id").asLong());
        var stored = repository.findById(id).orElseThrow();
        assertEquals("Producto actualizado S07", stored.getName());
        assertEquals(0, new BigDecimal("125").compareTo(stored.getPrice()));
        assertEquals(2L, stored.getCategory().getId());

        var delete = send("DELETE", "/api/products/" + id, null);
        assertEquals(204, delete.statusCode());
        assertEquals("", delete.body());
        assertFalse(repository.existsById(id));
        assertEquals(404, send("GET", "/api/products/" + id, null).statusCode());
        assertEquals(404, send("DELETE", "/api/products/" + id, null).statusCode());
    }

    @Test
    void rejectedUpdateLeavesTheOriginalProductUnchanged() throws Exception {
        long id = createOwnProduct();
        long countBefore = repository.count();
        var result = send("PUT", "/api/products/" + id,
                body("Cambio rechazado", "200", false, Long.MAX_VALUE));
        assertEquals(404, result.statusCode());
        var stored = repository.findById(id).orElseThrow();
        assertEquals("Producto de prueba S07", stored.getName());
        assertEquals(1L, stored.getCategory().getId());
        assertEquals(0, new BigDecimal("90.50").compareTo(stored.getPrice()));
        assertTrue(stored.isAvailable());
        assertEquals(countBefore, repository.count());
    }

    @Test
    void rejectsBadInputAndMissingResourcesWithoutWriting() throws Exception {
        long before = repository.count();
        assertEquals(400, send("POST", "/api/products", body(" ", "10", true, 1)).statusCode());
        assertEquals(400, send("POST", "/api/products", body("Prueba", "-1", true, 1)).statusCode());
        assertEquals(400, send("POST", "/api/products", "{\"name\":\"Prueba\",\"price\":10,\"categoryId\":1}").statusCode());
        assertEquals(400, send("POST", "/api/products", "{malformed").statusCode());
        assertEquals(400, send("GET", "/api/products/abc", null).statusCode());
        assertEquals(404, send("POST", "/api/products", body("Prueba", "10", true, Long.MAX_VALUE)).statusCode());
        assertEquals(404, send("PUT", "/api/products/" + Long.MAX_VALUE, body("Prueba", "10", true, 1)).statusCode());
        assertEquals(before, repository.count());
    }

    @Test
    void putRequiresAllEditableFields() throws Exception {
        long id = createOwnProduct();
        assertEquals(400, send("PUT", "/api/products/" + id, "{\"price\":20}").statusCode());
        assertEquals(0, new BigDecimal("90.50").compareTo(repository.findById(id).orElseThrow().getPrice()));
    }

    @Test
    void readsCategoriesAndKeepsPreviousQueriesAvailable() throws Exception {
        for (String path : List.of("/api/categories", "/api/products", "/api/products?categoryId=2",
                "/api/products/available", "/api/products/by-price?maxPrice=100")) {
            var response = send("GET", path, null);
            assertEquals(200, response.statusCode(), path);
            assertTrue(mapper.readTree(response.body()).isArray());
        }
        assertEquals("[]", send("GET", "/api/products?categoryId=" + Long.MAX_VALUE, null).body());
    }

    @Test
    void rollsBackEvenAfterSqlWasSentToMySql() {
        // Apoyo docente: transacción externa que incluye la llamada al servicio real.
        // No añadimos una ruta de fallo ni un parámetro especial a la aplicación.
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        long[] insertedId = new long[1];
        var error = assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            ProductRequest request = new ProductRequest();
            request.setName("Producto rollback S07");
            request.setPrice(new BigDecimal("10.00"));
            request.setAvailable(true);
            request.setCategoryId(1L);
            var product = service.create(request); // Se une a la transacción activa.
            insertedId[0] = product.getId();
            createdIds.add(product.getId());
            repository.flush(); // Enviar SQL no equivale a COMMIT.
            assertTrue(repository.existsById(product.getId()));
            throw new IllegalStateException("Fallo didáctico después del INSERT");
        }));
        assertEquals("Fallo didáctico después del INSERT", error.getMessage());
        assertTrue(insertedId[0] > 0);
        assertFalse(repository.existsById(insertedId[0])); // Consulta fuera de la transacción fallida.
    }

    @Test
    void exposesTheSameJsonShapeThroughDtos() throws Exception {
        var response = send("GET", "/api/products/1", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().contains("application/json"));
        JsonNode product = mapper.readTree(response.body());
        assertEquals(5, product.size());
        assertTrue(product.has("id") && product.has("name") && product.has("price") && product.has("available"));
        assertEquals(2, product.get("category").size());
        assertTrue(product.get("category").has("id") && product.get("category").has("name"));
        var categories = mapper.readTree(send("GET", "/api/categories", null).body());
        assertEquals(2, categories.get(0).size());
    }

    @Test
    void servesThePreservedFrontend() throws Exception {
        var home = send("GET", "/", null);
        assertEquals(200, home.statusCode());
        assertTrue(home.body().contains("@JavierCuadrosTech"));
        for (String path : List.of("/js/app.js", "/css/styles.css", "/images/product-placeholder.svg")) {
            assertEquals(200, send("GET", path, null).statusCode());
        }
    }

    @Test
    void conflictPreservesTheProductUntilItIsDeactivated() throws Exception {
        long id = createOwnProduct();
        var rejected = send("DELETE", "/api/products/" + id, null);
        assertEquals(409, rejected.statusCode());
        assertTrue(rejected.headers().firstValue("Content-Type").orElseThrow().contains("application/problem+json"));
        JsonNode error = mapper.readTree(rejected.body());
        assertEquals(409, error.path("status").asInt());
        assertTrue(error.path("detail").asText().contains("available"));
        assertTrue(repository.existsById(id));
        assertTrue(repository.findById(id).orElseThrow().isAvailable());
        assertEquals(200, send("PUT", "/api/products/" + id, body("Desactivado S07", "90.50", false, 1)).statusCode());
        assertEquals(204, send("DELETE", "/api/products/" + id, null).statusCode());
        assertFalse(repository.existsById(id));
    }

    @Test
    void invalidUpdateHasFieldErrorsAndDoesNotChangeStoredValues() throws Exception {
        long id = createOwnProduct();
        var rejected = send("PUT", "/api/products/" + id, body("", "-1", false, 1));
        assertEquals(400, rejected.statusCode());
        JsonNode problem = mapper.readTree(rejected.body());
        assertTrue(problem.path("errors").has("name"));
        assertTrue(problem.path("errors").has("price"));
        assertEquals("about:blank", problem.path("type").asText());
        assertFalse(problem.has("trace"));
        var stored = repository.findById(id).orElseThrow();
        assertEquals("Producto de prueba S07", stored.getName());
        assertTrue(stored.isAvailable());
        assertEquals(0, new BigDecimal("90.50").compareTo(stored.getPrice()));
    }

    private HttpResponse<String> send(String method, String path, String json) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (json != null) {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
