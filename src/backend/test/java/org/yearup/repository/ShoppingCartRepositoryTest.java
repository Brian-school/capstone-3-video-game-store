package org.yearup.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.jdbc.Sql;
import org.yearup.models.CartItem;
import org.yearup.models.ShoppingCartItem;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Sql(scripts = "classpath:test-insert-data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class ShoppingCartRepositoryTest {

    @Autowired
    ShoppingCartRepository shoppingCartRepository;

    // saves some junk data to the repository before every test
    @BeforeEach
    void addCartItems() {
        // userId, productId, quantity

        // user 1: 5 items
        saveCartItem(1, 10, 1);
        saveCartItem(1, 11, 3);
        saveCartItem(1, 12, 2);
        saveCartItem(1, 15, 1);
        saveCartItem(1, 23, 6);

        // user 2: 4 items, shares products 10 and 12 with user 1
        saveCartItem(2, 10, 4);
        saveCartItem(2, 12, 1);
        saveCartItem(2, 18, 2);
        saveCartItem(2, 31, 1);

        // user 3: 3 items, shares product 10 with users 1 and 2
        saveCartItem(3, 10, 2);
        saveCartItem(3, 27, 5);
        saveCartItem(3, 40, 1);

        // user 4: 1 item, shared with nobody
        saveCartItem(4, 55, 10);
    }

    private void saveCartItem(int userId, int productId, int quantity) {
        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setProductId(productId);
        item.setQuantity(quantity);
        shoppingCartRepository.save(item);
    }

    // test the custom methods
    @Test
    void findByUserIdReturnsOnlyTheOneUsersItems() {
        // arrange
        int userId = shoppingCartRepository.findAll().getFirst().getUserId();
        // act
        List<CartItem> actual = shoppingCartRepository.findByUserId(userId);
        // assert
        assertFalse(actual.isEmpty());
        assertTrue(actual.stream().allMatch(cartItem -> cartItem.getUserId() == userId));
    }

    @Test
    void findByUserIdAndProductIdReturnsOnlyCartItemsThatMatchBoth() {
        // arrange
        CartItem example = shoppingCartRepository.findAll().getFirst();
        int userId = example.getUserId();
        int productId = example.getProductId();
        // act
        CartItem actual = shoppingCartRepository.findByUserIdAndProductId(userId, productId);
        // assert
        assertEquals(userId, actual.getUserId());
        assertEquals(productId, actual.getProductId());
    }

    @Test
    void deleteByUserIdDoesntDeleteOtherUsersItems() {
        // arrange
        int userId = shoppingCartRepository.findAll().getFirst().getUserId();
        int numForThisUser = shoppingCartRepository.findByUserId(userId).size();
        long totalNum = shoppingCartRepository.count();
        long numForEveryoneElse = totalNum - (long) numForThisUser;
        // act
        shoppingCartRepository.deleteByUserId(userId);
        // assert
        List<CartItem> remaining = shoppingCartRepository.findAll();
        assertTrue(shoppingCartRepository.findByUserId(userId).isEmpty());
        assertEquals(numForEveryoneElse, remaining.size());
        assertTrue(remaining.stream().noneMatch(cartItem -> cartItem.getUserId() == userId));
    }
}
