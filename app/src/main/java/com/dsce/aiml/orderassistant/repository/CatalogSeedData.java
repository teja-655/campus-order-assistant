package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.Product;

import java.util.Arrays;
import java.util.List;

/**
 * Shared seed catalog and initial orders used by both SQLite and in-memory repositories.
 */
public final class CatalogSeedData {
    private CatalogSeedData() {
    }

    public static List<Product> initialProducts() {
        return Arrays.asList(
                new Product("P101", "DSCE Spiral Notebook", "Stationery", 120, 25,
                        "200-page A4 ruled spiral lab notebook for classes & observation work"),
                new Product("P102", "Blue Runner Campus Hoodie", "Apparel", 899, 8,
                        "Heavyweight cotton fleece navy hoodie with DSCE emblem"),
                new Product("P103", "Wireless Optical Mouse", "Electronics", 650, 12,
                        "2.4GHz silent ergonomic wireless mouse with USB receiver"),
                new Product("P104", "USB-C 6-in-1 Hub", "Electronics", 1499, 5,
                        "4K HDMI, dual USB 3.0, SD reader and PD charging hub for laptops"),
                new Product("P105", "Java OOP Lab Manual Print", "Books", 240, 15,
                        "Bound reference edition for 1BAIL306 OOPs with Java Programming"),
                new Product("P106", "Mechanical Gaming Keyboard", "Electronics", 2499, 0,
                        "Hot-swappable tactile mechanical keyboard (currently sold out)"),
                new Product("P107", "Insulated Steel Water Bottle", "Accessories", 499, 10,
                        "750ml double-wall stainless steel flask keeps drinks cold 18h"),
                new Product("P108", "Casio FX-991EX Scientific Calculator", "Electronics", 1299, 9,
                        "552-function natural textbook display calculator approved for engineering exams"),
                new Product("P109", "DSCE Minimalist Canvas Tote", "Accessories", 349, 18,
                        "Durable 12oz cotton canvas bag sized for laptops and lab record books"),
                new Product("P110", "Matte Black Gel Pen 5-Pack", "Stationery", 150, 30,
                        "0.5mm smooth quick-dry archival gel pens for neat lab records"),
                new Product("P111", "Foldable Aluminum Laptop Stand", "Accessories", 799, 7,
                        "6-angle ventilated ergonomic metal stand for 13 to 16 inch laptops"),
                new Product("P112", "DSA & Coding Interview Workbook", "Books", 380, 14,
                        "Solved trees, graphs, sorting and recursion exercises for 3rd semester"),
                new Product("P113", "DSCE Classic Embroidered Cap", "Apparel", 399, 11,
                        "Breathable navy cotton twill cap with stitched campus crest"),
                new Product("P114", "10000mAh Fast USB-C Power Bank", "Electronics", 1199, 6,
                        "22.5W dual-port slim portable battery pack for all-day campus labs"),
                new Product("P115", "A4 Flowchart & Graph Pad", "Stationery", 90, 20,
                        "50-sheet tear-off grid pad ideal for OOP block diagrams and dry runs")
        );
    }

    public static List<Order> initialOrders() {
        return Arrays.asList(
                new Order("10481", "P105", "Java OOP Lab Manual Print", 1, 240,
                        OrderStatus.DELIVERED, "2026-12-08", "2026-12-10"),
                new Order("10482", "P102", "Blue Runner Campus Hoodie", 1, 899,
                        OrderStatus.SHIPPED, "2026-12-11", "2026-12-15"),
                new Order("10483", "P103", "Wireless Optical Mouse", 1, 650,
                        OrderStatus.PLACED, "2026-12-13", "2026-12-16")
        );
    }
}
