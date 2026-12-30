package com.dsce.aiml.orderassistant.storage;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.repository.OrderRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQLite implementation of OrderRepository for Android persistence.
 */
public class SqliteOrderRepository implements OrderRepository {
    private final StoreDatabaseHelper dbHelper;

    public SqliteOrderRepository(StoreDatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    @Override
    public Optional<Order> findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Optional.empty();
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(StoreDatabaseHelper.TABLE_ORDERS, null,
                "order_id = ?", new String[]{id.trim()}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return Optional.of(readOrder(cursor));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Order> findAll() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Order> result = new ArrayList<>();
        try (Cursor cursor = db.query(StoreDatabaseHelper.TABLE_ORDERS, null,
                null, null, null, null, "CAST(order_id AS INTEGER) DESC")) {
            while (cursor.moveToNext()) {
                result.add(readOrder(cursor));
            }
        }
        return result;
    }

    @Override
    public void save(Order entity) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("order_id", entity.getOrderId());
        values.put("product_id", entity.getProductId());
        values.put("product_name", entity.getProductName());
        values.put("quantity", entity.getQuantity());
        values.put("unit_price", entity.getUnitPrice());
        values.put("total_amount", entity.getTotalAmount());
        values.put("promo_code", entity.getPromoCode());
        values.put("status", entity.getStatus().name());
        values.put("created_date", entity.getCreatedDate());
        values.put("expected_delivery_date", entity.getExpectedDeliveryDate());
        db.insertWithOnConflict(StoreDatabaseHelper.TABLE_ORDERS, null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public String nextOrderId() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int maxId = 10483;
        try (Cursor cursor = db.rawQuery(
                "SELECT MAX(CAST(order_id AS INTEGER)) FROM " + StoreDatabaseHelper.TABLE_ORDERS, null)) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                maxId = Math.max(maxId, cursor.getInt(0));
            }
        }
        return String.valueOf(maxId + 1);
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Order> result = new ArrayList<>();
        try (Cursor cursor = db.query(StoreDatabaseHelper.TABLE_ORDERS, null,
                "status = ?", new String[]{status.name()}, null, null, "CAST(order_id AS INTEGER) DESC")) {
            while (cursor.moveToNext()) {
                result.add(readOrder(cursor));
            }
        }
        return result;
    }

    private Order readOrder(Cursor cursor) {
        int qty = cursor.getInt(cursor.getColumnIndexOrThrow("quantity"));
        double unitPrice = cursor.getDouble(cursor.getColumnIndexOrThrow("unit_price"));
        int totalCol = cursor.getColumnIndex("total_amount");
        double totalAmount = (totalCol >= 0 && !cursor.isNull(totalCol))
                ? cursor.getDouble(totalCol)
                : -1;
        if (totalAmount < 0) {
            totalAmount = unitPrice * qty;
        }
        int promoCol = cursor.getColumnIndex("promo_code");
        String promoCode = (promoCol >= 0 && !cursor.isNull(promoCol))
                ? cursor.getString(promoCol)
                : "";

        return new Order(
                cursor.getString(cursor.getColumnIndexOrThrow("order_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("product_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("product_name")),
                qty,
                unitPrice,
                totalAmount,
                promoCode,
                OrderStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("status"))),
                cursor.getString(cursor.getColumnIndexOrThrow("created_date")),
                cursor.getString(cursor.getColumnIndexOrThrow("expected_delivery_date"))
        );
    }
}
