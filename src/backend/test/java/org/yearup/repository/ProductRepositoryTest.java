package org.yearup.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.jdbc.Sql;
import org.yearup.models.Product;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Sql(scripts = "classpath:test-insert-data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ProductRepositoryTest
{
    @Autowired
    private ProductRepository productRepository;

    @Test
    public void getById_shouldReturn_theCorrectProduct()
    {
        // arrange
        int productId = productRepository.findAll().getFirst().getProductId();

        // act
        Product actual = productRepository.findById(productId).orElse(null);

        // assert
        assertNotNull(actual, "Because product 1 should exist in the test database.");
        assertEquals(new BigDecimal("499.99"), actual.getPrice(), "Because I tried to get product 1 from the database.");
    }

    @Test
    public void findByCategoryIdShouldOnlyReturnItemsOfTheSameCategory () {
        // arrange
        // use a category ID which actually exists
        int categoryId = productRepository.findAll().getFirst().getCategoryId();
        // act
        List<Product> actual = productRepository.findByCategoryId(categoryId);
        // assert
        assertTrue(actual.stream().allMatch(product -> product.getCategoryId() == categoryId));
    }

    @Test
    public void updatingWithSaveReturnsUpdatedItem() {
        // arrange
        Product original = productRepository.findAll().getFirst();
        Product changed = productRepository.findAll().getFirst();
        changed.setStock(original.getStock() + 10);
        changed.setDescription("A really cool item");
        // act
        productRepository.save(changed);
        // assert
        assertTrue(productRepository.findById(changed.getProductId()).isPresent());
        assertEquals(changed, productRepository.findById(changed.getProductId()).get());
    }

    @Test
    public void findByCategoryIdWithUnrecognizedCategoryReturnsEmptyList () {
        // arrange
        int categoryId = 999;
        // act
        List<Product> actual = productRepository.findByCategoryId(categoryId);
        // assert
        assertTrue(actual.isEmpty());
    }
}
