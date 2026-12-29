package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatcher;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    // make sure the call to "get all products" actually returns all products
    // have claude make a list of products to spoof, and make it long, and make sure the service returns it

    @Mock
    ProductRepository productRepository;

    @InjectMocks
    ProductService productService;

    @Test
    void searchShouldReturnAllProductsWhenNullValuesPassed() {
        // arrange
        List<Product> products = new ArrayList<>(List.of(
                new Product(1, "Wireless Headphones", new BigDecimal("89.99"), 1, "Over-ear Bluetooth headphones with noise cancellation", "Audio", 42, true, "headphones.jpg"),
                new Product(2, "Mechanical Keyboard", new BigDecimal("119.50"), 1, "RGB backlit keyboard with tactile switches", "Accessories", 27, false, "keyboard.jpg"),
                new Product(3, "4K Monitor", new BigDecimal("329.00"), 1, "27-inch UHD display with USB-C input", "Displays", 13, true, "monitor.jpg"),
                new Product(4, "Denim Jacket", new BigDecimal("64.95"), 2, "Classic fit jacket in medium wash denim", "Outerwear", 58, false, "denim-jacket.jpg"),
                new Product(5, "Running Shoes", new BigDecimal("94.99"), 2, "Lightweight shoes with cushioned soles", "Footwear", 76, true, "running-shoes.jpg"),
                new Product(6, "Cotton T-Shirt", new BigDecimal("17.99"), 2, "Soft crew neck t-shirt in heather gray", "Tops", 210, false, "tshirt.jpg"),
                new Product(7, "Cast Iron Skillet", new BigDecimal("34.99"), 3, "Pre-seasoned 12-inch skillet", "Cookware", 35, false, "skillet.jpg"),
                new Product(8, "French Press", new BigDecimal("27.49"), 3, "34 oz glass coffee press with steel filter", "Coffee", 64, true, "french-press.jpg"),
                new Product(9, "Table Lamp", new BigDecimal("45.00"), 3, "Dimmable LED lamp with a walnut base", "Lighting", 0, false, "table-lamp.jpg"),
                new Product(10, "Throw Blanket", new BigDecimal("39.95"), 3, "Chunky knit blanket, 50 x 60 inches", "Bedding", 91, false, "blanket.jpg")
        ));

        when(productRepository.findAll()).thenReturn(products);

        // act
        List<Product> actual = productService.search(null, null, null, null);
        // assert
        assertTrue(actual.containsAll(products));
    }

    @Test
    void searchShouldReturnAllProductsOver50DollarsWhenPrompted() {
        // arrange

        // all priced over $50
        List<Product> products = new ArrayList<>(List.of(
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

        when(productRepository.findAll()).thenReturn(products);

        // act
        List<Product> actual = productService.search(null, fifty, null, null);
        // assert
        for (Product p : actual) {
            assertTrue(p.getPrice().compareTo(fifty) >= 0);
        }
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
}
