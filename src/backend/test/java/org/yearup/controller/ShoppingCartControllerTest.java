package org.yearup.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yearup.controllers.ShoppingCartController;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.models.User;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ShoppingCartController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class ShoppingCartControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    @MockitoBean
    ShoppingCartService shoppingCartService;

    @MockitoBean
    UserService userService;

    private static final int USER_ID = 7;

    private static final String BODY = """
            {"quantity": 3}
            """;

    // the controller looks up the logged in user by name to get their id
    @BeforeEach
    void setUpUser() {
        when(userService.getByUserName("joe")).thenReturn(new User(USER_ID, "joe", "hashed", "ROLE_USER"));
    }

    // a cart holding one product (id 15, $10.00 each)
    private ShoppingCart cartWithQuantity(int quantity) {
        ShoppingCartItem item = new ShoppingCartItem();
        item.setProduct(new Product(15, "Elden Ring", new BigDecimal("10.00"), 1,
                "Action RPG", "RPG", 10, true, "elden-ring.jpg"));
        item.setQuantity(quantity);
        ShoppingCart cart = new ShoppingCart();
        cart.add(item);
        return cart;
    }

    @Test
    void getCartReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(get("/cart"))
                // assert
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(shoppingCartService);
    }

    @Test
    void addToCartReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(post("/cart/products/15"))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(shoppingCartService);
    }

    @Test
    void updateCartReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(put("/cart/products/15").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(shoppingCartService);
    }

    @Test
    void clearCartReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(delete("/cart"))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(shoppingCartService);
    }

    @Test
    @WithMockUser(username = "joe")
    void getCartReturnsCartOfLoggedInUser() throws Exception {
        // arrange
        when(shoppingCartService.getByUserId(USER_ID)).thenReturn(cartWithQuantity(2));
        // act
        mockMvc.perform(get("/cart"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items['15'].quantity").value(2))
                .andExpect(jsonPath("$.total").value(20.0));
    }

    @Test
    @WithMockUser(username = "joe")
    void addToCartReturnsUpdatedCart() throws Exception {
        // arrange
        when(shoppingCartService.addToCart(15, USER_ID)).thenReturn(cartWithQuantity(1));
        // act
        mockMvc.perform(post("/cart/products/15"))
                // assert
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.items['15'].quantity").value(1));
    }

    @Test
    @WithMockUser(username = "joe")
    void addToCartReturns201() throws Exception {
        // arrange
        when(shoppingCartService.addToCart(15, USER_ID)).thenReturn(cartWithQuantity(1));
        // act
        mockMvc.perform(post("/cart/products/15"))
                // assert
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "joe")
    void addToCartReturns400WhenOutOfStock() throws Exception {
        // arrange
        when(shoppingCartService.addToCart(15, USER_ID)).thenThrow(new IllegalAccessError());
        // act
        mockMvc.perform(post("/cart/products/15"))
                // assert
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "joe")
    void updateCartPassesQuantityToServiceAndReturnsCart() throws Exception {
        // arrange
        when(shoppingCartService.updateCart(any(), anyInt(), anyInt())).thenReturn(cartWithQuantity(3));
        // act
        mockMvc.perform(put("/cart/products/15").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items['15'].quantity").value(3));
        verify(shoppingCartService).updateCart(argThat(item -> item.getQuantity() == 3), eq(USER_ID), eq(15));
    }

    @Test
    @WithMockUser(username = "joe")
    void updateCartReturns404WhenItemNotInCart() throws Exception {
        // arrange
        when(shoppingCartService.updateCart(any(), eq(USER_ID), eq(15))).thenThrow(new NoSuchElementException());
        // act
        mockMvc.perform(put("/cart/products/15").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "joe")
    void updateCartReturns400WhenNotEnoughStock() throws Exception {
        // arrange
        when(shoppingCartService.updateCart(any(), eq(USER_ID), eq(15))).thenThrow(new IllegalAccessError());
        // act
        mockMvc.perform(put("/cart/products/15").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "joe")
    void clearCartReturnsEmptyCart() throws Exception {
        // arrange
        when(shoppingCartService.clearCart(USER_ID)).thenReturn(new ShoppingCart());
        // act
        mockMvc.perform(delete("/cart"))
                // assert(s)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
        verify(shoppingCartService).clearCart(USER_ID);
    }
}
