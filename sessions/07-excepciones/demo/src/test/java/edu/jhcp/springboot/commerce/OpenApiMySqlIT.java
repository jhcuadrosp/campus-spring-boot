package edu.jhcp.springboot.commerce;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

// Comprueba el contrato generado por la aplicación real, no solo las anotaciones Java.
// Usa el mismo MySQL preparado para el CRUD. Estas pruebas solo consultan.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiMySqlIT {
    @Value("${local.server.port}") private int port;
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void publishesOnlyTheImplementedOperationsWithTeachingMetadata() throws Exception {
        JsonNode document = document();
        assertTrue(document.path("openapi").asText().startsWith("3."));
        assertEquals("Commerce API", document.at("/info/title").asText());
        assertEquals("@JavierCuadrosTech", document.at("/info/contact/name").asText());
        JsonNode paths = document.path("paths");
        assertEquals(5, paths.size());
        int operations = 0;
        for (JsonNode path : paths) {
            for (String method : List.of("get", "post", "put", "delete", "patch")) {
                if (path.has(method)) {
                    operations++;
                    assertFalse(path.path(method).path("summary").asText().isBlank());
                }
            }
        }
        assertEquals(8, operations);
        assertFalse(paths.path("/api/categories").has("post")); // El lab no viene resuelto.
        assertEquals("Productos", paths.path("/api/products").at("/get/tags/0").asText());
        assertEquals("Categorías", paths.path("/api/categories").at("/get/tags/0").asText());
    }

    @Test
    void distinguishesRequestAndResponseSchemasAndDocumentsValidation() throws Exception {
        JsonNode schemas = document().at("/components/schemas");
        assertFalse(schemas.has("Product"));
        assertFalse(schemas.has("Category"));
        JsonNode request = schemas.path("ProductRequest");
        assertEquals(4, request.path("properties").size());
        assertFalse(request.path("properties").has("id"));
        for (String name : List.of("name", "price", "available", "categoryId")) {
            boolean required = false;
            for (JsonNode field : request.path("required")) {
                if (field.asText().equals(name)) {
                    required = true;
                }
            }
            assertTrue(required, name + " debe estar documentado como obligatorio");
            assertFalse(request.path("properties").path(name).path("description").asText().isBlank());
            assertTrue(request.path("properties").path(name).has("example"));
        }
        assertEquals(120, request.at("/properties/name/maxLength").asInt());
        JsonNode response = schemas.path("ProductResponse").path("properties");
        assertEquals(5, response.size());
        assertFalse(response.has("categoryId"));
        assertTrue(response.path("category").toString().contains("CategoryResponse"));
        assertEquals(2, schemas.at("/CategoryResponse/properties").size());
    }

    @Test
    void documentsCreationLocationEmptyDeleteAndFilterParameters() throws Exception {
        JsonNode paths = document().path("paths");
        JsonNode post = paths.path("/api/products").path("post");
        assertTrue(post.at("/requestBody/required").asBoolean());
        assertTrue(post.path("requestBody").toString().contains("ProductRequest"));
        for (String code : List.of("201", "400", "404", "415")) {
            assertTrue(post.path("responses").has(code), code);
        }
        assertFalse(post.path("responses").has("200"));
        assertTrue(post.at("/responses/201/headers").has("Location"));
        assertTrue(post.at("/responses/201/content").toString().contains("ProductResponse"));
        JsonNode deleted = paths.path("/api/products/{id}").at("/delete/responses/204");
        assertFalse(deleted.has("content")); // 204 no promete un DTO ni JSON.
        JsonNode category = paths.path("/api/products").at("/get/parameters/0");
        assertEquals("categoryId", category.path("name").asText());
        assertEquals("query", category.path("in").asText());
        assertFalse(category.path("required").asBoolean());
        JsonNode maxPrice = paths.path("/api/products/by-price").at("/get/parameters/0");
        assertEquals("maxPrice", maxPrice.path("name").asText());
        assertTrue(maxPrice.path("required").asBoolean());
        // Contrastar una respuesta documentada con HTTP real.
        assertEquals(400, get("/api/products/by-price").statusCode());
        assertEquals(200, get("/api/products/by-price?maxPrice=100").statusCode());
    }

    @Test
    void servesSwaggerUiItsConfigurationAndAssets() throws Exception {
        var redirect = get("/swagger-ui.html");
        assertTrue(redirect.statusCode() >= 300 && redirect.statusCode() < 400);
        String location = redirect.headers().firstValue("Location").orElseThrow();
        assertTrue(location.contains("/swagger-ui/index.html"));
        var page = get("/swagger-ui/index.html");
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("swagger-ui"));
        for (String path : List.of("/swagger-ui/swagger-ui.css", "/swagger-ui/swagger-ui-bundle.js",
                "/swagger-ui/swagger-initializer.js")) {
            assertEquals(200, get(path).statusCode(), path);
        }
        var config = get("/v3/api-docs/swagger-config");
        assertEquals(200, config.statusCode());
        assertEquals("/v3/api-docs", mapper.readTree(config.body()).path("url").asText());
    }

    @Test
    void documentsProblemsWithoutAdvertisingConflictOnUnrelatedOperations() throws Exception {
        JsonNode document = document();
        JsonNode paths = document.path("paths");
        JsonNode post = paths.path("/api/products").path("post");
        assertTrue(post.at("/responses/400/content").has("application/problem+json"));
        assertTrue(post.at("/responses/400/content").toString().contains("ValidationProblemDetail"));
        assertTrue(document.at("/components/schemas/ValidationProblemDetail").toString().contains("errors"));
        JsonNode delete = paths.path("/api/products/{id}").path("delete");
        assertTrue(delete.at("/responses/409/content").has("application/problem+json"));
        assertTrue(delete.at("/responses/409/content").toString().contains("ProblemDetail"));
        assertFalse(post.path("responses").has("409"));
        assertTrue(post.path("responses").has("500"));
        assertTrue(paths.path("/api/categories").at("/get/responses").has("500"));
    }

    private JsonNode document() throws Exception {
        var response = get("/v3/api-docs");
        assertEquals(200, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }

    private HttpResponse<String> get(String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
