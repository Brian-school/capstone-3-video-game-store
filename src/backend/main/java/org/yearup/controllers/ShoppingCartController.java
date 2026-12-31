package org.yearup.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.models.User;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.NoSuchElementException;

// convert this class to a REST controller
// only logged in users should have access to these actions
@RestController
@RequestMapping("/cart")
@PreAuthorize("isAuthenticated()")
@CrossOrigin
@AllArgsConstructor
public class ShoppingCartController
{
    // a shopping cart controller depends on the service layer
    private ShoppingCartService shoppingCartService;
    private UserService userService;


    // each method in this controller requires a Principal object as a parameter
    @GetMapping
    public ResponseEntity<ShoppingCart> getCart(Principal principal) {
        int userId = getUserIdFromPrincipal(principal);

        ShoppingCart cart = shoppingCartService.getByUserId(userId);
        return ResponseEntity.ok(cart);
    }

    // add a POST method to add a product to the cart - the url should be
    // https://localhost:8080/cart/products/15  (15 is the productId to be added)
    // return the updated cart with status 201 Created
    @PostMapping("/products/{productID}")
    public ResponseEntity<ShoppingCart> addToCart (@PathVariable int productID, Principal principal) {
        int userId = getUserIdFromPrincipal(principal);
        try {
            ShoppingCart shoppingCart = shoppingCartService.addToCart(productID, userId);
            return new ResponseEntity<>(shoppingCart, HttpStatus.CREATED);
        } catch (IllegalAccessError e) {
            // user requested an item which is out of stock
            return ResponseEntity.badRequest().build();
        }

    }

    // add a PUT method to update an existing product in the cart - the url should be
    // https://localhost:8080/cart/products/15  (15 is the productId to be updated)
    // the BODY should be a ShoppingCartItem - quantity is the only value that will be updated; return the cart (200 OK)
    @PutMapping("/products/{productID}")
    public ResponseEntity<ShoppingCart> updateProductInCart(
            @PathVariable int productID,
            @RequestBody ShoppingCartItem shoppingCartItem,
            Principal principal) {
        int userId = getUserIdFromPrincipal(principal);
        try {
            ShoppingCart shoppingCart = shoppingCartService.updateCart(shoppingCartItem, userId, productID);
            return ResponseEntity.ok(shoppingCart);
        } catch (NoSuchElementException e) {
            // shopping cart item does not exist
            return ResponseEntity.notFound().build();
        } catch (IllegalAccessError e) {
            // when a user requests more stock than is available, tell them so
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping
    public ResponseEntity<ShoppingCart> clearCart(Principal principal) {
        int userId = getUserIdFromPrincipal(principal);
        ShoppingCart shoppingCart = shoppingCartService.clearCart(userId);
        return ResponseEntity.ok(shoppingCart);
    }

    // helper methods

    private int getUserIdFromPrincipal (Principal principal) {
        String userName = principal.getName();
        User user = userService.getByUserName(userName);
        return user.getId();
    }
}
