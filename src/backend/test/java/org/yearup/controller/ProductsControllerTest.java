package org.yearup.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yearup.models.Product;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProductService;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductsController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class ProductsControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean
    ProductService productService;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    // these objects are the "arrange" for several of the tests below
    private final Product product = new Product(1, "Smart Watch", new BigDecimal("199.99"), 1,
            "Fitness watch", "Wearables", 38, true, "smart-watch.jpg");

    private static final String BODY = """
            {"name": "Smart Watch", "price": 199.99, "categoryId": 1, "stock": 38}
            """;

    @Test
    void getByIdReturnsProduct() throws Exception {
        // arrange
        when(productService.getById(1)).thenReturn(product);
        // act
        mockMvc.perform(get("/products/1"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Smart Watch"));
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        // arrange above
        // act
        mockMvc.perform(get("/products/9999"))
                // assert
                .andExpect(status().isNotFound());
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        // arrange, act
        mockMvc.perform(get("/products?cat=1&minPrice=50&subCategory=Audio"))
                // assert(s)
                .andExpect(status().isOk());
        verify(productService).search(1, new BigDecimal("50"), null, "Audio");
    }

    @Test
    void addProductReturns401WhenLoggedOut() throws Exception {
        // arrange above
        // act
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void addProductReturns403ForNonAdmin() throws Exception {
        // arrange above
        // act
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isForbidden());
        verify(productService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addProductReturns201ForAdmin() throws Exception {
        // arrange
        when(productService.create(any(Product.class))).thenReturn(product);
        // act
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(1));
    }
}