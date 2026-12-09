package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.net.http.*;
import java.security.SecureRandom;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

// Perfil mysql-it: servidor y MySQL reales; limpia exclusivamente IDs creados aquí.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdministrationMySqlIT {
    @Value("${local.server.port}") int port;
    @Autowired ProductRepository products;
    @Autowired CategoryRepository categories;
    final List<Long> productIds = new ArrayList<>();
    final List<Long> categoryIds = new ArrayList<>();
    final HttpClient client = HttpClient.newHttpClient();
    final JsonMapper mapper = JsonMapper.builder().build();
    String token;
    static final String PASSWORD = UUID.randomUUID().toString();
    @DynamicPropertySource static void credentials(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32]; new SecureRandom().nextBytes(key);
        registry.add("commerce.auth.username", () -> "integration-user");
        registry.add("commerce.auth.password", () -> PASSWORD);
        registry.add("commerce.jwt.secret", () -> HexFormat.of().formatHex(key));
        registry.add("commerce.jwt.ttl-seconds", () -> "900");
    }
    @BeforeEach void login() throws Exception {
        var response = send("POST", "/api/auth/login", "{\"username\":\"integration-user\",\"password\":\"" + PASSWORD + "\"}", false);
        assertEquals(200, response.statusCode(), response.body());
        token = mapper.readTree(response.body()).get("accessToken").asText();
    }
    @AfterEach void cleanup() {
        for (Long id : productIds) if (products.existsById(id)) products.deleteById(id);
        for (Long id : categoryIds) if (categories.existsById(id)) categories.deleteById(id);
    }
    HttpResponse<String> send(String method, String path, String body, boolean authenticated) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (body != null) request.header("Content-Type", "application/json");
        if (authenticated) request.header("Authorization", "Bearer " + token);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
    long createCategory() throws Exception {
        var response = send("POST", "/api/categories", "{\"name\":\"Categoría IT S08\"}", true);
        assertEquals(201, response.statusCode(), response.body());
        long id = mapper.readTree(response.body()).get("id").asLong(); categoryIds.add(id);
        assertEquals("/api/categories/" + id, response.headers().firstValue("Location").orElseThrow());
        return id;
    }
    String product(long category, boolean available) {
        return "{\"name\":\"Producto IT S08\",\"price\":25,\"available\":" + available + ",\"categoryId\":" + category + "}";
    }
    @Test void fullAdministrationHonorsBothBusinessRules() throws Exception {
        long category = createCategory();
        assertEquals(200, send("GET", "/api/categories/" + category, null, false).statusCode());
        assertEquals(200, send("PUT", "/api/categories/" + category, "{\"name\":\"Categoría actualizada IT\"}", true).statusCode());
        var created = send("POST", "/api/products", product(category, true), true);
        assertEquals(201, created.statusCode(), created.body());
        long id = mapper.readTree(created.body()).get("id").asLong(); productIds.add(id);
        assertEquals(409, send("DELETE", "/api/categories/" + category, null, true).statusCode());
        assertEquals(409, send("DELETE", "/api/products/" + id, null, true).statusCode());
        assertTrue(products.existsById(id)); assertTrue(categories.existsById(category));
        assertEquals(200, send("PUT", "/api/products/" + id, product(category, false), true).statusCode());
        var deleted = send("DELETE", "/api/products/" + id, null, true);
        assertEquals(204, deleted.statusCode()); assertEquals("", deleted.body());
        assertEquals(204, send("DELETE", "/api/categories/" + category, null, true).statusCode());
        assertEquals(404, send("GET", "/api/categories/" + category, null, false).statusCode());
    }
    @Test void deniedAndInvalidWritesPreserveData() throws Exception {
        long category = createCategory();
        long before = categories.count();
        for (String method : List.of("PUT", "DELETE")) {
            assertEquals(401, send(method, "/api/categories/" + category,
                    method.equals("PUT") ? "{\"name\":\"No cambiar\"}" : null, false).statusCode());
        }
        assertEquals(401, send("POST", "/api/categories", "{\"name\":\"No crear\"}", false).statusCode());
        var invalid = send("PUT", "/api/categories/" + category, "{\"name\":\"\"}", true);
        assertEquals(400, invalid.statusCode()); assertTrue(mapper.readTree(invalid.body()).path("errors").has("name"));
        assertEquals(before, categories.count());
        assertEquals("Categoría IT S08", categories.findById(category).orElseThrow().getName());
        long productCount = products.count();
        assertEquals(401, send("POST", "/api/products", product(category, true), false).statusCode());
        assertEquals(productCount, products.count());
    }
    @Test void openApiAndStaticPagesRemainPublic() throws Exception {
        var response = send("GET", "/v3/api-docs", null, false);
        assertEquals(200, response.statusCode(), response.body());
        var doc = mapper.readTree(response.body());
        assertEquals("bearer", doc.at("/components/securitySchemes/bearerAuth/scheme").asText());
        for (String resource : List.of("products", "categories")) {
            var path = doc.path("paths").path("/api/" + resource);
            assertFalse(path.path("get").has("security"));
            assertEquals(1, path.path("post").path("security").size());
            assertTrue(path.path("post").path("responses").has("401"));
        }
        for (String path : List.of("/", "/admin.html", "/css/styles.css", "/js/app.js", "/js/auth.js")) {
            assertEquals(200, send("GET", path, null, false).statusCode(), path);
        }
        var swagger = send("GET", "/swagger-ui.html", null, false);
        assertTrue(swagger.statusCode() == 302 || swagger.statusCode() == 200);
    }
    @Test void meNeedsTokenAndNoHttpSessionIsCreated() throws Exception {
        assertEquals(401, send("GET", "/api/auth/me", null, false).statusCode());
        var response = send("GET", "/api/auth/me", null, true);
        assertEquals(200, response.statusCode());
        assertEquals("integration-user", mapper.readTree(response.body()).path("username").asText());
        assertFalse(response.headers().firstValue("Set-Cookie").orElse("").contains("JSESSIONID"));
    }
}
