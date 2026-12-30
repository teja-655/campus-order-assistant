package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Product;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * In-memory ProductRepository backed by LinkedHashMap and Java Streams API.
 * Used directly by fast JUnit unit tests.
 */
public class InMemoryProductRepository implements ProductRepository {
    private final Map<String, Product> products = new LinkedHashMap<>();

    public InMemoryProductRepository() {
        for (Product product : CatalogSeedData.initialProducts()) {
            products.put(product.getId(), product);
        }
    }

    @Override
    public Optional<Product> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(products.get(id.trim().toUpperCase(Locale.ROOT)));
    }

    @Override
    public List<Product> findAll() {
        return new ArrayList<>(products.values());
    }

    @Override
    public void save(Product entity) {
        products.put(entity.getId(), entity);
    }

    @Override
    public List<Product> search(String query) {
        return search(query, false);
    }

    @Override
    public List<Product> search(String query, boolean onlyInStock) {
        String normalized = query == null ? "" : query.trim();
        return products.values().stream()
                .filter(p -> !onlyInStock || p.getStock() > 0)
                .filter(p -> ProductSearchMatcher.matches(p, normalized))
                .sorted(Comparator.comparing(Product::getId))
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Product> findFirstMatch(String productIdOrName) {
        if (productIdOrName == null || productIdOrName.trim().isEmpty()) {
            return Optional.empty();
        }
        Optional<Product> byId = findById(productIdOrName);
        if (byId.isPresent()) {
            return byId;
        }
        List<Product> matches = search(productIdOrName, false);
        return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
    }

    @Override
    public void updateStock(String productId, int newStock) throws OrderNotFoundException {
        Product product = findById(productId)
                .orElseThrow(() -> new OrderNotFoundException("Product not found: " + productId));
        product.setStock(newStock);
    }

    @Override
    public List<Product> findAlternatives(String category, String excludeProductId) {
        String targetCategory = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        return products.values().stream()
                .filter(p -> p.getStock() > 0)
                .filter(p -> !p.getId().equalsIgnoreCase(excludeProductId))
                .sorted(Comparator.comparingInt(p ->
                        p.getCategory().toLowerCase(Locale.ROOT).equals(targetCategory) ? 0 : 1))
                .limit(3)
                .collect(Collectors.toList());
    }
}
