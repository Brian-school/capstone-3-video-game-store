package org.yearup.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.*;
import org.yearup.repository.OrderRepository;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
@AllArgsConstructor
public class OrderService {
    ShoppingCartService shoppingCartService;

    OrderLineItemService orderLineItemService;

    ProfileService profileService;

    OrderRepository orderRepository;

    ProductService productService;

    public Order createOrder (int userId) throws NoSuchElementException, InstantiationException {
        ShoppingCart cart = shoppingCartService.getByUserId(userId);
        Profile profile = profileService.getProfile(userId);
        BigDecimal orderTotal = cart.getTotal();

        Order newOrder = new Order();

        if (cart.getItems().isEmpty()) {
            throw new InstantiationException();
        }

        newOrder.setUserId(userId);
        newOrder.setDate(LocalDate.now());
        newOrder.setAddress(profile.getAddress());
        newOrder.setCity(profile.getCity());
        newOrder.setState(profile.getState());
        newOrder.setZip(profile.getZip());
        newOrder.setShippingAmount(orderTotal);

        Order finalOrder = orderRepository.save(newOrder);

        // add all items on the order to the orderLineItem repository
        int numProducts = productService
                .search(null,null,null,null)
                .size();
        for (int i = 0; i < numProducts; i++) {
            ShoppingCartItem item = cart.get(i);

            if (item == null) {
                continue;
            }

            // already indexing by productId, so we can just use the loop iterator directly
            BigDecimal salesPrice = productService.getById(i).getPrice();

            OrderLineItem orderLineItem = new OrderLineItem();
            orderLineItem.setProductId(i);
            orderLineItem.setOrderId(finalOrder.getOrderId());
            orderLineItem.setQuantity(item.getQuantity());
            orderLineItem.setDiscount(item.getDiscountPercent());
            orderLineItem.setSalesPrice(salesPrice);

            orderLineItemService.addOrderLineItem(orderLineItem);
        }

        // final step, clear the shopping cart associated with the order
        shoppingCartService.clearCart(userId);
        return finalOrder;
    }
}
