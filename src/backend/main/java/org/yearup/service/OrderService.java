package org.yearup.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.*;
import org.yearup.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Random;

@Service
@AllArgsConstructor
public class OrderService {
    ShoppingCartService shoppingCartService;

    OrderLineItemService orderLineItemService;

    ProfileService profileService;

    OrderRepository orderRepository;

    ProductService productService;

    private void updateProductStock(int productId, Product product, int quantity) {
        // this shouldn't fail, since we grabbed the product out of the database just before calling this method
        product.setStock(product.getStock() - quantity);
        productService.update(productId, product);
    }

    public Order createOrder (int userId) throws NoSuchElementException, InstantiationException {
        ShoppingCart cart = shoppingCartService.getByUserId(userId);
        Profile profile = profileService.getProfile(userId);

        Order newOrder = new Order();

        if (cart.getItems().isEmpty()) {
            throw new InstantiationException();
        }

        // calculate shipping amount
        // creating something which calculates the shipping rate is a whole project in itself,
        // so for now we'll just generate some random number in a range and use that
        Random r = new Random();
        BigDecimal shippingAmount = BigDecimal.valueOf(r.nextInt(20000), 2);

        newOrder.setUserId(userId);
        newOrder.setDate(LocalDate.now());
        newOrder.setAddress(profile.getAddress());
        newOrder.setCity(profile.getCity());
        newOrder.setState(profile.getState());
        newOrder.setZip(profile.getZip());
        newOrder.setShippingAmount(shippingAmount);

        Order finalOrder = orderRepository.save(newOrder);

        // add all items on the order to the orderLineItem repository
        for (ShoppingCartItem item : cart.getItems().values()) {
            // would just loop over all products by productid, but removing a product could make it buggy
            final int i = item.getProductId();
            final ShoppingCartItem shoppingCartItem = cart.get(i);

            if (shoppingCartItem == null) {
                continue;
            }

            if (shoppingCartItem.getQuantity() == 0) {
                // skip this item, this is how the frontend marks it as being removed from the cart
                continue;
            }

            final Product currentProduct = productService.getById(i);

            // when a customer orders a particular product, the product stock should be reduced
            updateProductStock(i, currentProduct, shoppingCartItem.getQuantity());

            BigDecimal salesPrice = currentProduct.getPrice();

            OrderLineItem orderLineItem = new OrderLineItem();
            orderLineItem.setProductId(i);
            orderLineItem.setOrderId(finalOrder.getOrderId());
            orderLineItem.setQuantity(shoppingCartItem.getQuantity());
            orderLineItem.setDiscount(shoppingCartItem.getDiscountPercent());
            orderLineItem.setSalesPrice(salesPrice);

            orderLineItemService.addOrderLineItem(orderLineItem);
        }

        // final step, clear the shopping cart associated with the order
        shoppingCartService.clearCart(userId);
        return finalOrder;
    }
}
