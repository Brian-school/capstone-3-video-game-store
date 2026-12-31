package org.yearup.service;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.repository.ShoppingCartRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@AllArgsConstructor
public class ShoppingCartService
{
    // a shopping cart is built from cart rows plus a product lookup for each row
    private final ShoppingCartRepository shoppingCartRepository;
    private final ProductService productService;


    public ShoppingCart getByUserId(int userId)
    {
        // load the user's cart rows, look up each product, and build the ShoppingCart
        return buildCart(userId);
    }

    public ShoppingCart addToCart(int productId, int userId) throws IllegalAccessError{
        CartItem item = shoppingCartRepository.findByUserIdAndProductId(userId, productId);

        // items in a shopping cart are saved as individual cartItem objects in the database (as rows)
        // to update the quantity, you would need to grab the cartItem associated with both the userId and productId
        // and update its details (specifically quantity when adding and the item already exists)
        if (item == null) {
            item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(0);
        }

        if (productService.getById(productId).getStock() > item.getQuantity()) {
            item.setQuantity(item.getQuantity() + 1);
        } else {
            // not enough stock for the user to add one
            throw new IllegalAccessError();
        }

        shoppingCartRepository.save(item);
        return buildCart(userId);
    }

    @Transactional
    public ShoppingCart clearCart(int userId) {
        // should delete every item associated with the user
        shoppingCartRepository.deleteByUserId(userId);
        return buildCart(userId);
    }

    private ShoppingCart buildCart(int userId) {
        // load the user's cart rows, look up each product, and build the ShoppingCart
        List<CartItem> cartItems = shoppingCartRepository.findByUserId(userId);
        ShoppingCart userCart = new ShoppingCart();
        for (CartItem c : cartItems) {
            // look up product
            Product cartItemProduct = productService.getById(c.getProductId());
            // build shopping cart
            ShoppingCartItem shoppingCartItem = new ShoppingCartItem();
            shoppingCartItem.setProduct(cartItemProduct);
            shoppingCartItem.setQuantity(c.getQuantity());

            userCart.add(shoppingCartItem);
        }
        return userCart;
    }


    public ShoppingCart updateCart(ShoppingCartItem shoppingCartItem, int userId, int productID)
            throws NoSuchElementException, IllegalAccessError {
        CartItem item = shoppingCartRepository.findByUserIdAndProductId(userId, productID);

        // if the item isn't already in the cart, we shouldn't be able to update it
        if (item == null) {
            throw new NoSuchElementException();
        }

        // quantity check, shouldnt be able to put more on the cart than what is available
        if (productService.getById(productID).getStock() >= shoppingCartItem.getQuantity()) {
            item.setQuantity(shoppingCartItem.getQuantity());
        } else {
            throw new IllegalAccessError();
        }

        shoppingCartRepository.save(item);
        return buildCart(userId);
    }
}
