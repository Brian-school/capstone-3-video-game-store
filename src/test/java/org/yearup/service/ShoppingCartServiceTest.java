package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.repository.ProductRepository;
import org.yearup.repository.ShoppingCartRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ShoppingCartServiceTest {

    @InjectMocks
    ShoppingCartService shoppingCartService;

    @Mock
    ShoppingCartRepository shoppingCartRepository;

    @Mock
    ProductService productService;

    @Test
    void addToCartAddsItemToCart () {
        // arrange
        int productId = 15;
        int userId = 1;

        Product product = new Product(productId, "Smart Watch", new BigDecimal("199.99"), 1,
                "Fitness tracking watch with heart rate monitor", "Wearables", 38, true, "smart-watch.jpg");

        CartItem cartItem = new CartItem();
        cartItem.setUserId(userId);
        cartItem.setProductId(productId);
        cartItem.setQuantity(1);

        when(shoppingCartRepository.findByUserId(userId)).thenReturn(List.of(cartItem));
        when(productService.getById(productId)).thenReturn(product);
        // act
        ShoppingCart actual = shoppingCartService.addToCart(productId, userId);
        // assert
        ShoppingCartItem checkActual = actual.get(productId);
        CartItem checkShoppingCartItem = new CartItem();
        checkShoppingCartItem.setQuantity(checkActual.getQuantity());
        checkShoppingCartItem.setProductId(checkActual.getProduct().getProductId());

        assertEquals(cartItem.getProductId(), checkShoppingCartItem.getProductId());
        assertEquals(cartItem.getQuantity(), checkShoppingCartItem.getQuantity());
    }

    @Test
    void clearCartShouldCreateAnEmptyCart () {
        // arrange
        int userId = 1;

        // act
        ShoppingCart actual = shoppingCartService.clearCart(userId);
        // assert
        verify(shoppingCartRepository).deleteByUserId(userId); // ensures the "deleteByUserId" method is called,
                                                               // which will delete all cartItem objects in the database
                                                               // associated with that userId
        assertTrue(actual.getItems().isEmpty());
    }

    @Test
    void updateCartShouldThrowExceptionWhenUpdatingNonexistentItem () {
        // arrange
        int userId = 1;
        int productId = 1;
        ShoppingCartItem shoppingCartItem = new ShoppingCartItem();
        shoppingCartItem.setQuantity(2);
        // no items have been added to the repository, so it shouldnt return anything to the service layer
        when(shoppingCartRepository.findByUserIdAndProductId(userId, productId)).thenReturn(null);
        // act + assert
        assertThrows(NoSuchElementException.class, () -> shoppingCartService.updateCart(shoppingCartItem, userId, productId));

    }
}
