package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;

import java.util.List;

/**
 * Contract for customer order persistence and queries.
 */
public interface OrderRepository extends Repository<Order, String> {
    String nextOrderId();

    List<Order> findByStatus(OrderStatus status);
}
