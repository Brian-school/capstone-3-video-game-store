package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    // make sure the call to "get all products" actually returns all products
    // have claude make a list of products to spoof, and make it long, and make sure the service returns it

    @Mock
    ProductRepository productRepository;

    @InjectMocks
    ProductService productService;

    // all priced under $50
    final List<Product> productsUnder50 = new ArrayList<>(List.of(
            new Product(11, "USB-C Cable", new BigDecimal("12.99"), 1, "6-foot braided charging cable", "Accessories", 300, false, "usb-c-cable.jpg"),
            new Product(12, "Wireless Mouse", new BigDecimal("24.99"), 1, "Ergonomic mouse with silent clicks", "Accessories", 85, true, "mouse.jpg"),
            new Product(13, "Phone Case", new BigDecimal("19.95"), 1, "Shock-absorbing clear case", "Accessories", 140, false, "phone-case.jpg"),
            new Product(14, "Baseball Cap", new BigDecimal("22.00"), 2, "Adjustable cotton twill cap", "Hats", 67, false, "cap.jpg"),
            new Product(15, "Wool Socks", new BigDecimal("14.50"), 2, "Pack of 3 cushioned hiking socks", "Socks", 120, false, "socks.jpg"),
            new Product(16, "Leather Belt", new BigDecimal("32.00"), 2, "Black leather belt with metal buckle", "Accessories", 48, true, "belt.jpg"),
            new Product(17, "Coffee Mug", new BigDecimal("9.99"), 3, "12 oz ceramic mug", "Coffee", 175, false, "mug.jpg"),
            new Product(18, "Cutting Board", new BigDecimal("26.75"), 3, "Reversible bamboo cutting board", "Kitchen Tools", 55, false, "cutting-board.jpg"),
            new Product(19, "Scented Candle", new BigDecimal("16.00"), 3, "Lavender soy candle", "Decor", 92, true, "candle.jpg"),
            new Product(20, "Bath Towel Set", new BigDecimal("42.99"), 3, "Set of 4 cotton towels", "Bath", 31, false, "towels.jpg")
    ));

    // first 5 over $50, last 5 under $50
    final List<Product> productsMixed = new ArrayList<>(List.of(
            new Product(21, "Gaming Headset", new BigDecimal("99.99"), 1, "Surround sound headset with boom mic", "Audio", 36, true, "headset.jpg"),
            new Product(22, "External SSD", new BigDecimal("109.00"), 1, "1 TB portable solid state drive", "Storage", 47, false, "ssd.jpg"),
            new Product(23, "Rain Jacket", new BigDecimal("84.95"), 2, "Packable waterproof jacket", "Outerwear", 26, false, "rain-jacket.jpg"),
            new Product(24, "Air Fryer", new BigDecimal("119.99"), 3, "5-quart digital air fryer", "Appliances", 20, true, "air-fryer.jpg"),
            new Product(25, "Knife Set", new BigDecimal("72.50"), 3, "8-piece stainless steel set with block", "Kitchen Tools", 15, false, "knife-set.jpg"),
            new Product(26, "Laptop Sleeve", new BigDecimal("21.99"), 1, "Padded sleeve for 14-inch laptops", "Accessories", 73, false, "laptop-sleeve.jpg"),
            new Product(27, "Phone Stand", new BigDecimal("15.49"), 1, "Adjustable aluminum desk stand", "Accessories", 110, false, "phone-stand.jpg"),
            new Product(28, "Knit Scarf", new BigDecimal("28.00"), 2, "Soft ribbed knit scarf", "Accessories", 61, true, "scarf.jpg"),
            new Product(29, "Mixing Bowls", new BigDecimal("33.95"), 3, "Set of 3 stainless steel bowls", "Kitchen Tools", 39, false, "mixing-bowls.jpg"),
            new Product(30, "Picture Frame", new BigDecimal("13.25"), 3, "8 x 10 inch black wood frame", "Decor", 88, false, "picture-frame.jpg")
    ));

    BigDecimal fifty = new BigDecimal(50);

    @Test
    void searchShouldReturnAllProductsWhenNullValuesPassed() {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);

        // act
        List<Product> actual = productService.search(null, null, null, null);
        // assert
        assertTrue(actual.containsAll(productsMixed));
        assertFalse(actual.isEmpty());
    }

    @Test
    void searchShouldReturnAllProductsOverMinPriceWhenPrompted() {
        // arrange, as well as arranged above
        when(productRepository.findAll()).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.search(null, fifty, null, null);
        // assert
        assertTrue(actual.stream().allMatch(product -> product.getPrice().compareTo(fifty) >= 0));
        assertFalse(actual.isEmpty());
    }

    @Test
    void searchShouldReturnProductsBelowMaxPriceWhenPrompted () {
        // arrange, as well as arrange above
        when(productRepository.findAll()).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.search(null, null, fifty, null);
        // assert
        assertTrue(actual.stream().allMatch(product -> product.getPrice().compareTo(fifty) <= 0));
        assertFalse(actual.isEmpty());
    }

    @Test
    void searchShouldReturnProductsWithRequestedCategoryId () {
        // arrange, as well as arrange above
        when(productRepository.findAll()).thenReturn(productsMixed);
        int categoryId = productsMixed.getFirst().getCategoryId();
        // act
        List<Product> actual = productService.search(
                categoryId,
                null,
                null,
                null);
        // assert
        assertTrue(actual.stream().allMatch(product -> product.getCategoryId() == categoryId));
        assertFalse(actual.isEmpty());
    }

    @Test
    void searchShouldReturnResultsWithTheSameSubcategory () {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);
        String subcategory = productsMixed.getFirst().getSubCategory();
        // act
        List<Product> actual = productService.search(null, null, null, subcategory);
        // assert
        assertTrue(actual.stream().allMatch(product -> product.getSubCategory().equals(subcategory)));
        assertFalse(actual.isEmpty());
    }

    @Test
    void updateShouldUpdateAllFields() {
        // arrange
        int id = 30;
        Product oldProduct = new Product(id,
                "Picture Frame",
                new BigDecimal("13.25"),
                3,
                "8 x 10 inch black wood frame",
                "Decor",
                88,
                false,
                "picture-frame.jpg");

        Product newProduct = new Product(id,
                "Knit Scarf",
                new BigDecimal("28.00"),
                2,
                "Soft ribbed knit scarf",
                "Accessories",
                61,
                true,
                "scarf.jpg");
        when(productRepository.findById(1)).thenReturn(Optional.of(oldProduct));
        when(productRepository.save(ArgumentMatchers.any(Product.class))).thenAnswer(i -> i.getArgument(0));

        // act
        Product actual = productService.update(1, newProduct);

        // assert
        assertEquals(newProduct, actual);
    }

    @Test
    void searchShouldIgnoreCaseOfSubcategory () {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.search(null, null, null, "aCCESSORIES");
        // assert
        assertEquals(3, actual.size());
        assertTrue(actual.stream().allMatch(product -> product.getSubCategory().equals("Accessories")));
    }

    @Test
    void searchShouldCombineAllFilters () {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.search(1, new BigDecimal("20"), fifty, "Accessories");
        // assert
        // the phone stand is too cheap, and the scarf is in another category
        assertEquals(1, actual.size());
        assertEquals("Laptop Sleeve", actual.getFirst().getName());
    }

    @Test
    void searchShouldIncludePricesEqualToMinAndMax () {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);
        Product example = productsMixed.get(4);
        BigDecimal exactPrice = example.getPrice();
        // act
        List<Product> actual = productService.search(null, exactPrice, exactPrice, null);
        // assert
        assertEquals(1, actual.size());
        assertEquals(example.getName(), actual.getFirst().getName());
    }

    @Test
    void searchShouldReturnEmptyListWhenNothingMatches () {
        // arrange
        when(productRepository.findAll()).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.search(999, null, null, null);
        // assert
        assertTrue(actual.isEmpty());
    }

    @Test
    void listByCategoryIdShouldReturnProductsFromRepository () {
        // arrange
        when(productRepository.findByCategoryId(1)).thenReturn(productsMixed);
        // act
        List<Product> actual = productService.listByCategoryId(1);
        // assert
        assertEquals(productsMixed, actual);
    }

    @Test
    void getByIdShouldReturnProduct () {
        // arrange
        Product product = productsMixed.getFirst();
        when(productRepository.findById(21)).thenReturn(Optional.of(product));
        // act
        Product actual = productService.getById(21);
        // assert
        assertEquals(product, actual);
    }

    @Test
    void getByIdShouldReturnNullWhenMissing () {
        // arrange
        when(productRepository.findById(999)).thenReturn(Optional.empty());
        // act
        Product actual = productService.getById(999);
        // assert
        assertNull(actual);
    }

    @Test
    void createShouldResetIdToZero () {
        // arrange
        // an id of 0 makes the database create a new row, instead of overwriting product 21
        Product product = productsMixed.getFirst();
        when(productRepository.save(product)).thenReturn(product);
        // act
        Product actual = productService.create(product);
        // assert
        assertEquals(0, actual.getProductId());
        verify(productRepository).save(product);
    }

    @Test
    void updateShouldThrowWhenProductIsMissing () {
        // arrange
        Product product = productsMixed.getFirst();
        when(productRepository.findById(999)).thenReturn(Optional.empty());
        // act + assert
        assertThrows(NoSuchElementException.class, () -> productService.update(999, product));
        verify(productRepository, never()).save(ArgumentMatchers.any());
    }

    @Test
    void deleteShouldDeleteById () {
        // arrange, act
        productService.delete(21);
        // assert
        verify(productRepository).deleteById(21);
    }
}
