package com.dsce.aiml.orderassistant.storage;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.repository.CatalogSeedData;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * SQLite database helper persisting store inventory, orders, wishlist, and shopping cart.
 */
public class StoreDatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "campus_store.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_PRODUCTS = "products";
    public static final String TABLE_ORDERS = "orders";
    public static final String TABLE_WISHLIST = "wishlist";
    public static final String TABLE_CART = "cart";

    public StoreDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PRODUCTS + " ("
                + "id TEXT PRIMARY KEY, "
                + "name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "price REAL NOT NULL, "
                + "stock INTEGER NOT NULL, "
                + "description TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_ORDERS + " ("
                + "order_id TEXT PRIMARY KEY, "
                + "product_id TEXT NOT NULL, "
                + "product_name TEXT NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "unit_price REAL NOT NULL, "
                + "total_amount REAL NOT NULL DEFAULT -1, "
                + "promo_code TEXT NOT NULL DEFAULT '', "
                + "status TEXT NOT NULL, "
                + "created_date TEXT NOT NULL, "
                + "expected_delivery_date TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WISHLIST + " ("
                + "product_id TEXT PRIMARY KEY)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CART + " ("
                + "product_id TEXT PRIMARY KEY, "
                + "quantity INTEGER NOT NULL)");

        seedInitialData(db, false);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WISHLIST + " (product_id TEXT PRIMARY KEY)");
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CART + " (product_id TEXT PRIMARY KEY, quantity INTEGER NOT NULL)");
            try {
                db.execSQL("ALTER TABLE " + TABLE_ORDERS + " ADD COLUMN total_amount REAL NOT NULL DEFAULT -1");
            } catch (SQLException ignored) {
            }
            try {
                db.execSQL("ALTER TABLE " + TABLE_ORDERS + " ADD COLUMN promo_code TEXT NOT NULL DEFAULT ''");
            } catch (SQLException ignored) {
            }
            seedInitialData(db, true);
        }
    }

    public void resetDemoData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_CART, null, null);
            db.delete(TABLE_WISHLIST, null, null);
            db.delete(TABLE_ORDERS, null, null);
            db.delete(TABLE_PRODUCTS, null, null);
            seedInitialData(db, false);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Set<String> getWishlistIds() {
        Set<String> ids = new LinkedHashSet<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_WISHLIST, new String[]{"product_id"},
                null, null, null, null, null)) {
            while (cursor.moveToNext()) {
                ids.add(cursor.getString(0));
            }
        }
        return ids;
    }

    public void setWishlisted(String productId, boolean saved) {
        SQLiteDatabase db = getWritableDatabase();
        if (saved) {
            ContentValues values = new ContentValues();
            values.put("product_id", productId);
            db.insertWithOnConflict(TABLE_WISHLIST, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        } else {
            db.delete(TABLE_WISHLIST, "product_id = ?", new String[]{productId});
        }
    }

    public Map<String, Integer> getCartQuantities() {
        Map<String, Integer> items = new LinkedHashMap<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_CART, new String[]{"product_id", "quantity"},
                null, null, null, null, null)) {
            while (cursor.moveToNext()) {
                int qty = cursor.getInt(1);
                if (qty > 0) {
                    items.put(cursor.getString(0), qty);
                }
            }
        }
        return items;
    }

    public void setCartQuantity(String productId, int quantity) {
        SQLiteDatabase db = getWritableDatabase();
        if (quantity <= 0) {
            db.delete(TABLE_CART, "product_id = ?", new String[]{productId});
        } else {
            ContentValues values = new ContentValues();
            values.put("product_id", productId);
            values.put("quantity", quantity);
            db.insertWithOnConflict(TABLE_CART, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public void clearCart() {
        getWritableDatabase().delete(TABLE_CART, null, null);
    }

    private void seedInitialData(SQLiteDatabase db, boolean mergeOnly) {
        int strategy = mergeOnly ? SQLiteDatabase.CONFLICT_IGNORE : SQLiteDatabase.CONFLICT_REPLACE;
        for (Product product : CatalogSeedData.initialProducts()) {
            ContentValues values = new ContentValues();
            values.put("id", product.getId());
            values.put("name", product.getName());
            values.put("category", product.getCategory());
            values.put("price", product.getPrice());
            values.put("stock", product.getStock());
            values.put("description", product.getDescription());
            db.insertWithOnConflict(TABLE_PRODUCTS, null, values, strategy);
        }

        if (!mergeOnly) {
            for (Order order : CatalogSeedData.initialOrders()) {
                ContentValues values = new ContentValues();
                values.put("order_id", order.getOrderId());
                values.put("product_id", order.getProductId());
                values.put("product_name", order.getProductName());
                values.put("quantity", order.getQuantity());
                values.put("unit_price", order.getUnitPrice());
                values.put("total_amount", order.getTotalAmount());
                values.put("promo_code", order.getPromoCode());
                values.put("status", order.getStatus().name());
                values.put("created_date", order.getCreatedDate());
                values.put("expected_delivery_date", order.getExpectedDeliveryDate());
                db.insertWithOnConflict(TABLE_ORDERS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
        }
    }
}
