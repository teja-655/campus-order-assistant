package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * In-memory OrderRepository backed by LinkedHashMap.
 */
public class InMemoryOrderRepository implements OrderRepository {
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private int sequence = 10483;

    public InMemoryOrderRepository() {
        for (Order order : CatalogSeedData.initialOrders()) {
            orders.put(order.getOrderId(), order);
        }
    }

    @Override
    public Optional<Order> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(orders.get(id.trim()));
    }

    @Override
    public List<Order> findAll() {
        List<Order> list = new ArrayList<>(orders.values());
        Collections.reverse(list);
        return list;
    }

    @Override
    public void save(Order entity) {
        orders.put(entity.getOrderId(), entity);
        try {
            int numericId = Integer.parseInt(entity.getOrderId());
            if (numericId > sequence) {
                sequence = numericId;
            }
        } catch (NumberFormatException ignored) {
        }
    }

    @Override
    public String nextOrderId() {
        sequence += 1;
        return String.valueOf(sequence);
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        return orders.values().stream()
                .filter(o -> o.getStatus() == status)
                .collect(Collectors.toList());
    }
}
