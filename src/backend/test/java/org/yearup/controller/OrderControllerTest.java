package org.yearup.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yearup.controllers.OrderController;
import org.yearup.models.Order;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.OrderService;
import org.yearup.service.UserService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class OrderControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    @MockitoBean
    OrderService orderService;

    @MockitoBean
    UserService userService;

    private static final int USER_ID = 7;

    @Test
    void checkoutReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(post("/orders"))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(username = "joe")
    void checkoutReturns201WithOrder() throws Exception {
        // arrange
        Order order = new Order(42, USER_ID, LocalDate.of(2026, 1, 15), "789 Oak Avenue",
                "Dallas", "TX", "75051", new BigDecimal("13.79"));
        when(userService.getIdByUsername("joe")).thenReturn(USER_ID);
        when(orderService.createOrder(USER_ID)).thenReturn(order);
        // act
        mockMvc.perform(post("/orders"))
                // assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(42))
                .andExpect(jsonPath("$.shippingAmount").value(13.79));
    }

    @Test
    @WithMockUser(username = "joe")
    void checkoutReturns404WhenProfileMissing() throws Exception {
        // arrange
        when(userService.getIdByUsername("joe")).thenReturn(USER_ID);
        when(orderService.createOrder(USER_ID)).thenThrow(new NoSuchElementException("No value present"));
        // act
        mockMvc.perform(post("/orders"))
                // assert
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "joe")
    void checkoutReturns424WhenCartIsEmpty() throws Exception {
        // arrange
        when(userService.getIdByUsername("joe")).thenReturn(USER_ID);
        when(orderService.createOrder(USER_ID)).thenThrow(new InstantiationException());
        // act
        mockMvc.perform(post("/orders"))
                // assert
                .andExpect(status().isFailedDependency());
    }
}
