package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.controller.ProductController;
import edu.jhcp.springboot.commerce.dto.ProductRequest;
import edu.jhcp.springboot.commerce.dto.ProductResponse;
import edu.jhcp.springboot.commerce.dto.CategoryResponse;
import edu.jhcp.springboot.commerce.service.ProductService;
import edu.jhcp.springboot.commerce.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import java.math.BigDecimal;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// MockMvc usa el validador real: verifica @Valid sin arrancar MySQL.
class ProductValidationTest {
    private ProductService service;
    private MockMvc mvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void prepare() {
        service = mock(ProductService.class);
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ProductController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).setValidator(validator).build();
    }

    @AfterEach
    void closeValidator() { validator.close(); }

    private String body(String name, String price, String available, String categoryId) {
        return "{\"name\":\"" + name + "\",\"price\":" + price
                + ",\"available\":" + available + ",\"categoryId\":" + categoryId + "}";
    }

    @Test
    void rejectsInvalidNamesBeforeCallingService() throws Exception {
        for (String name : new String[]{"", "   ", "x".repeat(121)}) {
            mvc.perform(post("/api/products").contentType("application/json")
                .content(body(name, "10", "true", "1"))).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidPricesBeforeCallingService() throws Exception {
        for (String price : new String[]{"null", "-1", "1.001", "100000000"}) {
            mvc.perform(post("/api/products").contentType("application/json")
                .content(body("Prueba", price, "true", "1"))).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMissingAvailabilityAndNonPositiveCategory() throws Exception {
        mvc.perform(post("/api/products").contentType("application/json")
            .content(body("Prueba", "10", "null", "1"))).andExpect(status().isBadRequest());
        for (String id : new String[]{"null", "0", "-1"}) {
            mvc.perform(post("/api/products").contentType("application/json")
                .content(body("Prueba", "10", "true", id))).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void putAlsoValidatesTheEntireBody() throws Exception {
        mvc.perform(put("/api/products/1").contentType("application/json")
            .content("{\"price\":20}")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void acceptsZeroPriceAndFalseAndSerializesOnlyTheResponseContract() throws Exception {
        var response = new ProductResponse(42L, "Prueba", BigDecimal.ZERO, false,
                new CategoryResponse(1L, "Periféricos"));
        when(service.create(any(ProductRequest.class))).thenReturn(response);
        mvc.perform(post("/api/products").contentType("application/json")
            .content(body("Prueba", "0", "false", "1")))
            .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/products/42"))
            .andExpect(jsonPath("$.id").value(42)).andExpect(jsonPath("$.available").value(false))
            .andExpect(jsonPath("$.category.id").value(1))
            .andExpect(jsonPath("$.categoryId").doesNotExist());
        verify(service).create(any(ProductRequest.class));
    }

    @Test
    void rejectsWrongMediaTypeAndMalformedJson() throws Exception {
        mvc.perform(post("/api/products").contentType("text/plain").content("{}"))
            .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post("/api/products").contentType("application/json").content("{malformed"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
