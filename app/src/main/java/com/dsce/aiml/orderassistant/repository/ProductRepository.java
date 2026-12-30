package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Product;

import java.util.List;
import java.util.Optional;

/**
 * Contract for product catalog and inventory persistence.
 * Demonstrates method overloading on search(...).
 */
public interface ProductRepository extends Repository<Product, String> {
    List<Product> search(String query);

    List<Product> search(String query, boolean onlyInStock);

    Optional<Product> findFirstMatch(String productIdOrName);

    void updateStock(String productId, int newStock) throws OrderNotFoundException;

    List<Product> findAlternatives(String category, String excludeProductId);
}
