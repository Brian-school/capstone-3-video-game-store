package org.yearup.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "orderLineItems")
@Getter @Setter
@AllArgsConstructor
@NoArgsConstructor
public class OrderLineItem {
    // based on the preexisting table in the database
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int orderLineItemId;

    private int orderId;

    private int productId;

    private BigDecimal salesPrice;

    private int quantity;

    private BigDecimal discount;

}
