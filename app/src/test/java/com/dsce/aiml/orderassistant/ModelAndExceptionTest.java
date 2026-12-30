package com.dsce.aiml.orderassistant;

import com.dsce.aiml.orderassistant.exception.InvalidOrderStateException;
import com.dsce.aiml.orderassistant.exception.InvalidToolInputException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.exception.OutOfStockException;
import com.dsce.aiml.orderassistant.model.CartItem;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.Product;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for domain models, constructor chaining, cart items, and user-defined exceptions.
 */
public class ModelAndExceptionTest {

    @Test
    public void productConstructorChainingSetsDefaults() {
        Product p = new Product("p901", "Lab Record Book", 95.0);
        assertEquals("P901", p.getId());
        assertEquals("General", p.getCategory());
        assertEquals(10, p.getStock());
        assertTrue(p.isInStock(5));
        assertFalse(p.isInStock(11));
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeProductStockIsRejected() {
        new Product("P902", "Test Item", "Books", 100.0, -1);
    }

    @Test
    public void orderStatusRulesAndSpendTrackingFollowLifecycle() {
        Order placed = new Order("20001", "P101", "Notebook", 2, 120.0, "2026-12-13", "2026-12-16");
        assertEquals(240.0, placed.getTotalAmount(), 0.001);
        assertEquals(OrderStatus.PLACED, placed.getStatus());
        assertTrue(placed.canCancel());
        assertFalse(placed.canRefund());
        assertTrue(placed.isInProgress());
        assertTrue(placed.countsTowardSpend());

        placed.setStatus(OrderStatus.CANCELLED);
        assertFalse(placed.canCancel());
        assertTrue(placed.canRefund());
        assertFalse(placed.isInProgress());
        assertFalse(placed.countsTowardSpend());

        placed.setStatus(OrderStatus.SHIPPED);
        assertFalse(placed.canCancel());
        assertFalse(placed.canRefund());
        assertTrue(placed.isInProgress());

        placed.setStatus(OrderStatus.DELIVERED);
        assertFalse(placed.canCancel());
        assertTrue(placed.canRefund());
        assertFalse(placed.isInProgress());
    }

    @Test
    public void discountedOrderAndCartItemSubtotalWorkCorrectly() {
        Order discounted = new Order("20002", "P102", "Hoodie", 2, 899.0, 1618.0,
                "dsce10", OrderStatus.PLACED, "2026-12-14", "2026-12-17");
        assertEquals(1618.0, discounted.getTotalAmount(), 0.001);
        assertEquals("DSCE10", discounted.getPromoCode());
        assertTrue(discounted.formatSummary().contains("DSCE10"));

        Product item = new Product("P108", "Calculator", "Electronics", 1299.0, 9);
        CartItem cartItem = new CartItem(item, 2);
        assertEquals(2598.0, cartItem.getSubtotal(), 0.001);
    }

    @Test
    public void customExceptionsPreserveContextMessages() {
        OutOfStockException oos = new OutOfStockException("Keyboard", 0, 1);
        assertEquals("Keyboard", oos.getProductName());
        assertEquals(0, oos.getAvailableStock());
        assertTrue(oos.getMessage().contains("0 unit(s)"));

        assertTrue(new InvalidToolInputException("bad arg").getMessage().contains("bad arg"));
        assertTrue(new OrderNotFoundException("missing").getMessage().contains("missing"));
        assertTrue(new InvalidOrderStateException("shipped").getMessage().contains("shipped"));
    }
}
