package org.yearup.service;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.repository.ShoppingCartRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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

    // the tests below all use this user and product
    private static final int USER_ID = 1;
    private static final int PRODUCT_ID = 15;

    // makes the product service return a product with this much stock
    private void setUpProductWithStock(int stock) {
        Product product = new Product(PRODUCT_ID, "Smart Watch", new BigDecimal("10.00"), 1,
                "Fitness tracking watch", "Wearables", stock, true, "smart-watch.jpg");
        when(productService.getById(PRODUCT_ID)).thenReturn(product);
    }

    // makes the repository find a row for this product which is already in the user's cart
    private CartItem setUpExistingCartItem(int quantity) {
        CartItem cartItem = new CartItem();
        cartItem.setUserId(USER_ID);
        cartItem.setProductId(PRODUCT_ID);
        cartItem.setQuantity(quantity);
        when(shoppingCartRepository.findByUserIdAndProductId(USER_ID, PRODUCT_ID)).thenReturn(cartItem);
        return cartItem;
    }

    private ShoppingCartItem requestedQuantity(int quantity) {
        ShoppingCartItem shoppingCartItem = new ShoppingCartItem();
        shoppingCartItem.setQuantity(quantity);
        return shoppingCartItem;
    }

    @Test
    void addToCartSavesNewItemWithQuantityOfOne () {
        // arrange
        setUpProductWithStock(38);
        when(shoppingCartRepository.findByUserIdAndProductId(USER_ID, PRODUCT_ID)).thenReturn(null);
        // act
        shoppingCartService.addToCart(PRODUCT_ID, USER_ID);
        // assert
        // the captor grabs the cart item which was passed to the repository
        ArgumentCaptor<CartItem> captor = ArgumentCaptor.forClass(CartItem.class);
        verify(shoppingCartRepository).save(captor.capture());
        assertEquals(USER_ID, captor.getValue().getUserId());
        assertEquals(PRODUCT_ID, captor.getValue().getProductId());
        assertEquals(1, captor.getValue().getQuantity());
    }

    @Test
    void addToCartIncreasesQuantityWhenItemIsAlreadyInCart () {
        // arrange
        setUpProductWithStock(38);
        CartItem existing = setUpExistingCartItem(5);
        // act
        shoppingCartService.addToCart(PRODUCT_ID, USER_ID);
        // assert
        verify(shoppingCartRepository).save(existing); // the same row is saved again, not a new one
        assertEquals(6, existing.getQuantity());
    }

    @Test
    void addToCartThrowsWhenProductIsOutOfStock () {
        // arrange
        setUpProductWithStock(0);
        // act + assert
        assertThrows(IllegalAccessError.class, () -> shoppingCartService.addToCart(PRODUCT_ID, USER_ID));
        verify(shoppingCartRepository, never()).save(any());
    }

    @Test
    void addToCartThrowsWhenCartAlreadyHoldsAllTheStock () {
        // arrange
        setUpProductWithStock(5);
        setUpExistingCartItem(5);
        // act + assert
        assertThrows(IllegalAccessError.class, () -> shoppingCartService.addToCart(PRODUCT_ID, USER_ID));
        verify(shoppingCartRepository, never()).save(any());
    }

    @Test
    void updateCartChangesQuantity () {
        // arrange
        setUpProductWithStock(38);
        CartItem existing = setUpExistingCartItem(1);
        // act
        shoppingCartService.updateCart(requestedQuantity(4), USER_ID, PRODUCT_ID);
        // assert
        verify(shoppingCartRepository).save(existing);
        assertEquals(4, existing.getQuantity());
    }

    @Test
    void updateCartAllowsExactlyTheAmountInStock () {
        // arrange
        setUpProductWithStock(5);
        CartItem existing = setUpExistingCartItem(1);
        // act
        shoppingCartService.updateCart(requestedQuantity(5), USER_ID, PRODUCT_ID);
        // assert
        verify(shoppingCartRepository).save(existing);
        assertEquals(5, existing.getQuantity());
    }

    @Test
    void updateCartThrowsWhenOneMoreThanStockIsRequested () {
        // arrange
        setUpProductWithStock(5);
        CartItem existing = setUpExistingCartItem(1);
        // act + assert
        assertThrows(IllegalAccessError.class,
                () -> shoppingCartService.updateCart(requestedQuantity(6), USER_ID, PRODUCT_ID));
        verify(shoppingCartRepository, never()).save(any());
        assertEquals(1, existing.getQuantity());
    }

    @Test
    void updateCartAllowsQuantityOfZero () {
        // arrange
        // the frontend sets the quantity to 0 to remove an item
        setUpProductWithStock(5);
        CartItem existing = setUpExistingCartItem(3);
        // act
        shoppingCartService.updateCart(requestedQuantity(0), USER_ID, PRODUCT_ID);
        // assert
        verify(shoppingCartRepository).save(existing);
        assertEquals(0, existing.getQuantity());
    }
}
