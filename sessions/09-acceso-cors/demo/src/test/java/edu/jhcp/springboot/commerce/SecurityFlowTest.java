package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.config.SecurityConfig;
import edu.jhcp.springboot.commerce.security.SecurityProblemHandlers;
import edu.jhcp.springboot.commerce.controller.*;
import edu.jhcp.springboot.commerce.service.*;
import edu.jhcp.springboot.commerce.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.List;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Filtros reales, login real y firma real; servicios de catálogo simulados, sin MySQL.
@SpringJUnitConfig(SecurityFlowTest.Config.class)
@WebAppConfiguration
@TestPropertySource(properties = {"commerce.auth.admin.username=student", "commerce.auth.admin.password=test-password-only", "commerce.auth.customer.username=customer", "commerce.auth.customer.password=test-customer", "commerce.cors.origin=http://127.0.0.1:5500",
        "commerce.jwt.secret=secret-key-commerce-jhcp-spring-boot", "commerce.jwt.issuer=commerce-test", "commerce.jwt.ttl-seconds=900"})
class SecurityFlowTest {
    @Configuration @EnableWebMvc
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    @Import({SecurityConfig.class, SecurityProblemHandlers.class, AuthController.class, AuthService.class,
            JwtService.class, ProductController.class, CategoryController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean ProductService productService() { return mock(ProductService.class); }
        @Bean CategoryService categoryService() { return mock(CategoryService.class); }
    }
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filters;
    @Autowired ProductService products;
    @Autowired CategoryService categories;
    @Autowired JwtEncoder encoder;
    MockMvc mvc;
    JsonMapper mapper = JsonMapper.builder().build();
    @BeforeEach void setup() {
        reset(products, categories);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filters).build();
    }
    String login() throws Exception {
        var response = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"username\":\"student\",\"password\":\"test-password-only\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andReturn().getResponse();
        return mapper.readTree(response.getContentAsString()).get("accessToken").asText();
    }
    @Test void customerCanReadIdentityButCannotWrite() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"username\":\"customer\",\"password\":\"test-customer\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + mapper.readTree(body).get("accessToken").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", bearer))
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"));
        for (String resource : List.of("products", "categories")) {
            String path = "/api/" + resource;
            mvc.perform(post(path).header("Authorization", bearer)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
            mvc.perform(put(path + "/1").header("Authorization", bearer)).andExpect(status().isForbidden());
            mvc.perform(delete(path + "/1").header("Authorization", bearer)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(products, categories);
    }

    @Test void preflightChecksOriginBeforeAuthentication() throws Exception {
        String origin = "http://127.0.0.1:5500";
        mvc.perform(options("/api/auth/me").header("Origin", origin)
                .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", origin));
        mvc.perform(options("/api/auth/me").header("Origin", "http://127.0.0.1:5501")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    String signed(String issuer, Instant expires) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(issuer).subject("student").issuedAt(Instant.now().minusSeconds(600))
                        .expiresAt(expires).build())).getTokenValue();
    }
    @Test void publicCatalogWorksWithoutToken() throws Exception {
        when(categories.findAll()).thenReturn(List.of());
        mvc.perform(get("/api/categories")).andExpect(status().isOk());
        mvc.perform(get("/api/products")).andExpect(status().isOk());
    }
    @Test void writesRequireTokenBeforeCallingServices() throws Exception {
        for (String resource : List.of("products", "categories")) {
            mvc.perform(post("/api/" + resource).contentType("application/json").content("{}"))
                    .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
            mvc.perform(put("/api/" + resource + "/1").contentType("application/json").content("{}"))
                    .andExpect(status().isUnauthorized());
            mvc.perform(delete("/api/" + resource + "/1")).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(products, categories);
    }
    @Test void loginAndMeUseAuthenticatedSubject() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + login()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("student"));
    }
    @Test void badCredentialsHaveGeneric401Not500() throws Exception {
        for (String user : List.of("student", "unknown")) {
            mvc.perform(post("/api/auth/login").contentType("application/json")
                    .content("{\"username\":\"" + user + "\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos."));
        }
    }
    @Test void blankLoginGetsValidationErrors() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.username").isArray());
    }
    @Test void expiredAndWrongIssuerTokensFail() throws Exception {
        for (String token : List.of(signed("commerce-test", Instant.now().minusSeconds(60)),
                signed("another-issuer", Instant.now().plusSeconds(300)))) {
            mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        }
    }
    @Test void alteredSignatureFails() throws Exception {
        String token = login();
        int start = token.lastIndexOf('.') + 1;
        String altered = token.substring(0, start) + (token.charAt(start) == 'A' ? 'B' : 'A') + token.substring(start + 1);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + altered)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer malformed")).andExpect(status().isUnauthorized());
    }
    @Test void authenticatedInputStillValidated() throws Exception {
        mvc.perform(post("/api/products").header("Authorization", "Bearer " + login()).contentType("application/json")
                .content("{\"name\":\"\",\"price\":-1,\"available\":true,\"categoryId\":-1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.categoryId").isArray());
        verifyNoInteractions(products);
    }
    @Test void authenticatedDeleteReachesServiceAndPreservesConflict() throws Exception {
        doThrow(new edu.jhcp.springboot.commerce.exception.BusinessConflictException("Desactiva primero"))
                .when(products).delete(1L);
        mvc.perform(delete("/api/products/1").header("Authorization", "Bearer " + login()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Desactiva primero"));
        verify(products).delete(1L);
    }
}
