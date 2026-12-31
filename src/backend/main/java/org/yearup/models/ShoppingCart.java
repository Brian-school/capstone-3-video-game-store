package org.yearup.models;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Getter @Setter
public class ShoppingCart {
    private Map<Integer, ShoppingCartItem> items = new HashMap<>();

    public boolean contains(int productId)
    {
        return items.containsKey(productId);
    }

    public void add(ShoppingCartItem item)
    {
        items.put(item.getProductId(), item);
    }

    public ShoppingCartItem get(int productId)
    {
        return items.get(productId);
    }

    public BigDecimal getTotal()
    {
        BigDecimal total = items.values()
                            .stream()
                            .map(ShoppingCartItem::getLineTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total;
    }

}
