package org.yearup.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.OrderLineItem;
import org.yearup.repository.OrderLineItemRepository;

@Service
@AllArgsConstructor
public class OrderLineItemService {
    OrderLineItemRepository orderLineItemRepository;

    public OrderLineItem addOrderLineItem(OrderLineItem oli) {
        return orderLineItemRepository.save(oli);
    }
}
