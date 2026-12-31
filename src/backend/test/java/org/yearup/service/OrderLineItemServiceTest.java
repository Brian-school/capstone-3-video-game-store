package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.OrderLineItem;
import org.yearup.repository.OrderLineItemRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderLineItemServiceTest {

    @InjectMocks
    OrderLineItemService orderLineItemService;

    @Mock
    OrderLineItemRepository orderLineItemRepository;

    @Test
    void addOrderLineItemSavesLineItem() {
        // arrange
        OrderLineItem lineItem = new OrderLineItem(0, 42, 10, new BigDecimal("59.99"), 2, BigDecimal.ZERO);
        when(orderLineItemRepository.save(lineItem)).thenReturn(lineItem);
        // act
        OrderLineItem actual = orderLineItemService.addOrderLineItem(lineItem);
        // assert
        assertEquals(lineItem, actual);
    }
}
