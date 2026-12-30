package com.dsce.aiml.orderassistant.storage;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.repository.ProductRepository;
import com.dsce.aiml.orderassistant.repository.ProductSearchMatcher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * SQLite implementation of ProductRepository for Android persistence.
 */
public class SqliteProductRepository implements ProductRepository {
    private final StoreDatabaseHelper dbHelper;

    public SqliteProductRepository(StoreDatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    @Override
    public Optional<Product> findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Optional.empty();
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String key = id.trim().toUpperCase(Locale.ROOT);
        try (Cursor cursor = db.query(StoreDatabaseHelper.TABLE_PRODUCTS, null,
                "id = ?", new String[]{key}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return Optional.of(readProduct(cursor));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Product> findAll() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Product> result = new ArrayList<>();
        try (Cursor cursor = db.query(StoreDatabaseHelper.TABLE_PRODUCTS, null,
                null, null, null, null, "id ASC")) {
            while (cursor.moveToNext()) {
                result.add(readProduct(cursor));
            }
        }
        return result;
    }

    @Override
    public void save(Product entity) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", entity.getId());
        values.put("name", entity.getName());
        values.put("category", entity.getCategory());
        values.put("price", entity.getPrice());
        values.put("stock", entity.getStock());
        values.put("description", entity.getDescription());
        db.insertWithOnConflict(StoreDatabaseHelper.TABLE_PRODUCTS, null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public List<Product> search(String query) {
        return search(query, false);
    }

    @Override
    public List<Product> search(String query, boolean onlyInStock) {
        String normalized = query == null ? "" : query.trim();
        return findAll().stream()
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
        save(product);
    }

    @Override
    public List<Product> findAlternatives(String category, String excludeProductId) {
        String targetCategory = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        return findAll().stream()
                .filter(p -> p.getStock() > 0)
                .filter(p -> !p.getId().equalsIgnoreCase(excludeProductId))
                .sorted(Comparator.comparingInt(p ->
                        p.getCategory().toLowerCase(Locale.ROOT).equals(targetCategory) ? 0 : 1))
                .limit(3)
                .collect(Collectors.toList());
    }

    private Product readProduct(Cursor cursor) {
        return new Product(
                cursor.getString(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("category")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("price")),
                cursor.getInt(cursor.getColumnIndexOrThrow("stock")),
                cursor.getString(cursor.getColumnIndexOrThrow("description"))
        );
    }
}
