package org.yearup.controller;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.yearup.controllers.CategoriesController;
import org.yearup.controllers.ProductsController;
import org.yearup.models.Category;
import org.yearup.models.Product;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.CategoryService;
import org.yearup.service.ProductService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoriesController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
public class CategoryControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CategoryService categoryService;

    @MockitoBean
    ProductService productService;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    private static final String BODY = """
            {"name": "Consoles", "description": "Game consoles"}
            """;

    @Test
    void deleteReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(delete("/categories/1"))
                // assert
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteReturns403ForNonAdmin() throws Exception {
        // arrange, act
        mockMvc.perform(delete("/categories/1"))
                // assert
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteReturns204ForAdmin() throws Exception {
        // arrange, act
        mockMvc.perform(delete("/categories/1"))
                // assert
                .andExpect(status().isNoContent());
        verify(categoryService).delete(1);
    }

    @Test
    void getAllReturns200WhenNotLoggedIn () throws Exception{
        // arrange, act
        mockMvc.perform(get("/categories"))
                // assert
                .andExpect(status().isOk());
    }

    @Test
    void getReturns200WhenFound() throws Exception {
        // arrange,
        Category category = new Category(1, "Consoles", "Game consoles");
        when(categoryService.getById(1)).thenReturn(Optional.of(category));
        // act
        mockMvc.perform(get("/categories/1"))
                // assert
                .andExpect(status().isOk());
    }

    @Test
    void getProductsByIdReturnsProductsFromService() throws Exception {
        // arrange
        Product product = new Product(1, "Elden Ring", new BigDecimal("59.99"), 2,
                "Action RPG", "RPG", 10, true, "elden-ring.jpg");
        when(productService.listByCategoryId(2)).thenReturn(List.of(product));
        // act
        mockMvc.perform(get("/categories/2/products"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Elden Ring"));
    }

    @Test
    void getAllReturnsCategoriesFromService() throws Exception {
        // arrange
        when(categoryService.getAllCategories()).thenReturn(List.of(
                new Category(1, "Consoles", "Game consoles"),
                new Category(2, "Games", "Video games")));
        // act
        mockMvc.perform(get("/categories"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].name").value("Games"));
    }

    @Test
    void getReturns404WhenMissing() throws Exception {
        // arrange
        when(categoryService.getById(9999)).thenReturn(Optional.empty());
        // act
        mockMvc.perform(get("/categories/9999"))
                // assert
                .andExpect(status().isNotFound());
    }

    @Test
    void addReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(post("/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verify(categoryService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void addReturns403ForNonAdmin() throws Exception {
        // arrange, act
        mockMvc.perform(post("/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isForbidden());
        verify(categoryService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addReturns201ForAdmin() throws Exception {
        // arrange
        when(categoryService.create(any(Category.class)))
                .thenReturn(new Category(4, "Consoles", "Game consoles"));
        // act
        mockMvc.perform(post("/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryId").value(4));
    }

    @Test
    void updateReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(put("/categories/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verify(categoryService, never()).update(anyInt(), any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateReturns403ForNonAdmin() throws Exception {
        // arrange, act
        mockMvc.perform(put("/categories/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isForbidden());
        verify(categoryService, never()).update(anyInt(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateReturns200ForAdmin() throws Exception {
        // arrange
        when(categoryService.update(eq(1), any(Category.class)))
                .thenReturn(Optional.of(new Category(1, "Consoles", "Game consoles")));
        // act
        mockMvc.perform(put("/categories/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Consoles"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateReturns404WhenMissing() throws Exception {
        // arrange
        when(categoryService.update(eq(9999), any(Category.class))).thenReturn(Optional.empty());
        // act
        mockMvc.perform(put("/categories/9999").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isNotFound());
    }
}
