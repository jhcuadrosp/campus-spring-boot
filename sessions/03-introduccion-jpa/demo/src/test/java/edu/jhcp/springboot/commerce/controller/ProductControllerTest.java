package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.entity.Category;
import edu.jhcp.springboot.commerce.entity.Product;
import edu.jhcp.springboot.commerce.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Prueba HTTP aislada: el servicio simulado NO verifica JPA ni MySQL.
class ProductControllerTest {
    private ProductService service;
    private MockMvc mvc;
    private Product product;

    @BeforeEach
    void prepare() {
        service = mock(ProductService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ProductController(service)).build();
        product = new Product("Teclado", new BigDecimal("89.90"), true, new Category("Periféricos"));
    }

    @Test
    void listsProductsAndSerializesTheirCategory() throws Exception {
        when(service.findProducts(null)).thenReturn(List.of(product));
        mvc.perform(get("/api/products")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Teclado"))
            .andExpect(jsonPath("$[0].price").value(89.90))
            .andExpect(jsonPath("$[0].available").value(true))
            .andExpect(jsonPath("$[0].category.name").value("Periféricos"));
    }

    @Test
    void passesPathIdToService() throws Exception {
        when(service.findById(1L)).thenReturn(Optional.of(product));
        mvc.perform(get("/api/products/1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Teclado"));
        verify(service).findById(1L);
    }

    @Test
    void returns404ForMissingProduct() throws Exception {
        when(service.findById(999L)).thenReturn(Optional.empty());
        mvc.perform(get("/api/products/999")).andExpect(status().isNotFound())
            .andExpect(content().string(""));
    }

    @Test
    void passesCategoryParameterAndReturnsEmptyList() throws Exception {
        when(service.findProducts(2L)).thenReturn(List.of());
        mvc.perform(get("/api/products").param("categoryId", "2"))
            .andExpect(status().isOk()).andExpect(content().json("[]"));
        verify(service).findProducts(2L);
    }

    @Test
    void rejectsNonNumericParametersBeforeCallingService() throws Exception {
        mvc.perform(get("/api/products/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products").param("categoryId", "abc")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void doesNotExposeWrites() throws Exception {
        mvc.perform(post("/api/products")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    @Test
    void routesAvailableProductsAndAllowsEmptyResults() throws Exception {
        when(service.findAvailableProducts()).thenReturn(List.of(product), List.of());
        mvc.perform(get("/api/products/available")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].available").value(true));
        mvc.perform(get("/api/products/available")).andExpect(status().isOk())
            .andExpect(content().json("[]"));
        verify(service, times(2)).findAvailableProducts();
    }

    @Test
    void bindsDecimalPriceAndReturnsProducts() throws Exception {
        when(service.findProductsWithMaxPrice(new BigDecimal("89.90"))).thenReturn(List.of(product));
        mvc.perform(get("/api/products/by-price").param("maxPrice", "89.90"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Teclado"));
        verify(service).findProductsWithMaxPrice(new BigDecimal("89.90"));
    }

    @Test
    void rejectsMissingOrInvalidPrice() throws Exception {
        mvc.perform(get("/api/products/by-price")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products/by-price").param("maxPrice", "abc"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
