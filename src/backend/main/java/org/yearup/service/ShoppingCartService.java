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

    public ShoppingCart addToCart(int productId, int userId) {
        CartItem item = shoppingCartRepository.findByUserIdAndProductId(userId, productId);

        // items in a shopping cart are saved as individual cartItem objects in the database (as rows)
        // to update the quantity, you would need to grab the cartItem associated with both the userId and productId
        // and update its details (specifically quantity when adding and the item already exists)
        if (item == null) {
            item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(1);
        } else {
            item.setQuantity(item.getQuantity() + 1);
        }

        shoppingCartRepository.save(item);
        return buildCart(userId);
    }

    @Transactional
    public ShoppingCart clearCart(int userId) {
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


    public ShoppingCart updateCart(ShoppingCartItem shoppingCartItem, int userId, int productID) throws NoSuchElementException {
        CartItem item = shoppingCartRepository.findByUserIdAndProductId(userId, productID);

        // at time of writing, i'm not sure how the front end handles the updating of items in the shopping cart,
        // but if somehow an item sneaks in that isn't registered in the database we can just create it
        if (item == null) {
            throw new NoSuchElementException();
        } else {
            item.setQuantity(shoppingCartItem.getQuantity());
        }

        shoppingCartRepository.save(item);
        return buildCart(userId);
    }
}
