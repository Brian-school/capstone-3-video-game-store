package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.*;
import org.yearup.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @InjectMocks
    OrderService orderService;

    @Mock
    ShoppingCartService shoppingCartService;

    @Mock
    OrderLineItemService orderLineItemService;

    @Mock
    ProfileService profileService;

    @Mock
    OrderRepository orderRepository;

    @Mock
    ProductService productService;

    Profile profile = new Profile(1, "John", "Doe", "999-999-9999", "johnDoe@email.com", "1234 normal ave :)",
            "Normington", "West Normandy", "00001");

    ShoppingCart shoppingCart = new ShoppingCart(new HashMap<>());

    private static final int ORDER_ID = 42;

    // puts a product in the cart, and makes the product service return that product when it's looked up
    private Product addToCart(int productId, String price, int stock, int quantity) {
        Product product = new Product(productId, "Product " + productId, new BigDecimal(price), 1,
                "A product", "Action", stock, false, "product.jpg");
        ShoppingCartItem item = new ShoppingCartItem();
        item.setProduct(product);
        item.setQuantity(quantity);
        shoppingCart.add(item);
        // "Lenient" essentially means that I won't get an exception if this method is never called
        lenient().when(productService.getById(productId)).thenReturn(product);
        return product;
    }

    // makes the other services return the cart and profile above, and gives the saved order an id like the database would
    private void setUpCheckout() {
        when(shoppingCartService.getByUserId(profile.getUserId())).thenReturn(shoppingCart);
        lenient().when(profileService.getProfile(profile.getUserId())).thenReturn(profile);
        // lenient, because an order that gets rejected is never saved
        lenient().when(orderRepository.save(any(Order.class))).thenAnswer(i -> {
            Order order = i.getArgument(0);
            order.setOrderId(ORDER_ID);
            return order;
        });
    }

    // checks that a rejected order didn't change anything
    private void assertNothingChanged() {
        verify(orderRepository, never()).save(any());
        verify(orderLineItemService, never()).addOrderLineItem(any());
        verify(productService, never()).update(anyInt(), any());
        verify(shoppingCartService, never()).clearCart(anyInt());
    }

    @Test
    void createOrderCopiesAddressFromProfile() throws NoSuchElementException, InstantiationException{
        // arrange
        addToCart(10, "59.99", 20, 1);
        setUpCheckout();
        // act
        Order actual = orderService.createOrder(profile.getUserId());
        // assert
        assertEquals(profile.getAddress(), actual.getAddress());
        assertEquals(profile.getCity(), actual.getCity());
        assertEquals(profile.getState(), actual.getState());
        assertEquals(profile.getZip(), actual.getZip());
    }

    @Test
    void createOrderSavesOrderForTheUserWithTodayDate() throws InstantiationException {
        // arrange
        addToCart(10, "59.99", 20, 1);
        setUpCheckout();
        LocalDate before = LocalDate.now();
        // act
        Order actual = orderService.createOrder(profile.getUserId());
        // assert
        verify(orderRepository).save(actual);
        assertEquals(ORDER_ID, actual.getOrderId());
        assertEquals(profile.getUserId(), actual.getUserId());
        // a range instead of an exact date, in case the test runs right at midnight
        assertFalse(actual.getDate().isBefore(before));
        assertFalse(actual.getDate().isAfter(LocalDate.now()));
    }

    @Test
    void createOrderCreatesOneLineItemPerProduct() throws InstantiationException {
        // arrange
        final String itemOnePrice = "59.99";
        final String itemTwoPrice = "19.99";
        addToCart(10, itemOnePrice, 20, 2);
        addToCart(11, itemTwoPrice, 20, 3);
        setUpCheckout();
        // act
        orderService.createOrder(profile.getUserId());
        // assert
        // the captor collects every line item which was passed to the service
        ArgumentCaptor<OrderLineItem> captor = ArgumentCaptor.forClass(OrderLineItem.class);
        verify(orderLineItemService, times(2)).addOrderLineItem(captor.capture());
        List<OrderLineItem> lineItems = captor.getAllValues();

        OrderLineItem itemOne = lineItems.stream().filter(l -> l.getProductId() == 10).findFirst().orElseThrow();
        assertEquals(ORDER_ID, itemOne.getOrderId());
        assertEquals(2, itemOne.getQuantity());
        assertEquals(new BigDecimal(itemOnePrice), itemOne.getSalesPrice());

        OrderLineItem itemTwo = lineItems.stream().filter(l -> l.getProductId() == 11).findFirst().orElseThrow();
        assertEquals(ORDER_ID, itemTwo.getOrderId());
        assertEquals(3, itemTwo.getQuantity());
        assertEquals(new BigDecimal(itemTwoPrice), itemTwo.getSalesPrice());
    }

    @Test
    void createOrderReducesStockByQuantityOrdered() throws InstantiationException {
        // arrange
        Product product = addToCart(10, "59.99", 20, 3);
        setUpCheckout();
        // act
        orderService.createOrder(profile.getUserId());
        // assert
        verify(productService).update(10, product);
        assertEquals(17, product.getStock());
    }

    @Test
    void createOrderCanSellTheLastOneInStock() throws InstantiationException {
        // arrange
        Product product = addToCart(10, "59.99", 3, 3);
        setUpCheckout();
        // act
        orderService.createOrder(profile.getUserId());
        // assert
        verify(productService).update(10, product);
        assertEquals(0, product.getStock());
    }

    @Test
    void createOrderSkipsItemsWithQuantityZero() throws InstantiationException {
        // arrange
        addToCart(10, "59.99", 20, 1);
        Product removed = addToCart(11, "19.99", 20, 0);
        setUpCheckout();
        // act
        orderService.createOrder(profile.getUserId());
        // assert
        ArgumentCaptor<OrderLineItem> captor = ArgumentCaptor.forClass(OrderLineItem.class);
        verify(orderLineItemService).addOrderLineItem(captor.capture()); // only called once
        assertEquals(10, captor.getValue().getProductId());
        verify(productService, never()).update(eq(11), any());
        assertEquals(20, removed.getStock());
    }

    @Test
    void createOrderClearsTheCart() throws InstantiationException {
        // arrange
        addToCart(10, "59.99", 20, 1);
        setUpCheckout();
        // act
        orderService.createOrder(profile.getUserId());
        // assert
        verify(shoppingCartService).clearCart(profile.getUserId());
    }

    @Test
    void createOrderSetsShippingWithinTheExpectedRange() throws InstantiationException {
        // arrange
        addToCart(10, "59.99", 1000, 1);
        setUpCheckout();
        // shipping is random, so try it several times
        for (int i = 0; i < 100; i++) {
            // act
            BigDecimal shipping = orderService.createOrder(profile.getUserId()).getShippingAmount();
            // assert
            assertTrue(shipping.compareTo(BigDecimal.ZERO) >= 0);
            assertTrue(shipping.compareTo(new BigDecimal("199.99")) <= 0);
        }
    }

    @Test
    void createOrderThrowsWhenCartIsEmpty() {
        // arrange
        setUpCheckout();
        // act + assert
        assertThrows(InstantiationException.class, () -> orderService.createOrder(profile.getUserId()));
        assertNothingChanged();
    }

    @Test
    void createOrderThrowsWhenProfileIsMissing() {
        // arrange
        addToCart(10, "59.99", 20, 1);
        setUpCheckout();
        when(profileService.getProfile(profile.getUserId())).thenThrow(new NoSuchElementException());
        // act + assert
        assertThrows(NoSuchElementException.class, () -> orderService.createOrder(profile.getUserId()));
        assertNothingChanged();
    }
}
