package com.dsce.aiml.orderassistant;

import com.dsce.aiml.orderassistant.exception.InvalidOrderStateException;
import com.dsce.aiml.orderassistant.exception.InvalidToolInputException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.exception.OutOfStockException;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.InMemoryOrderRepository;
import com.dsce.aiml.orderassistant.repository.InMemoryProductRepository;
import com.dsce.aiml.orderassistant.tool.CancelOrderTool;
import com.dsce.aiml.orderassistant.tool.CheckInventoryTool;
import com.dsce.aiml.orderassistant.tool.CreateOrderTool;
import com.dsce.aiml.orderassistant.tool.OrderInsightsTool;
import com.dsce.aiml.orderassistant.tool.ProcessRefundTool;
import com.dsce.aiml.orderassistant.tool.PromoPricing;
import com.dsce.aiml.orderassistant.tool.RecommendProductsTool;
import com.dsce.aiml.orderassistant.tool.SearchProductsTool;
import com.dsce.aiml.orderassistant.tool.ToolRegistry;
import com.dsce.aiml.orderassistant.tool.TrackOrderTool;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for polymorphic ToolRegistry and all eight store tools.
 */
public class ToolRegistryAndToolsTest {

    private InMemoryProductRepository productRepo;
    private InMemoryOrderRepository orderRepo;
    private ToolRegistry registry;

    @Before
    public void setUp() {
        productRepo = new InMemoryProductRepository();
        orderRepo = new InMemoryOrderRepository();
        registry = new ToolRegistry(Arrays.asList(
                new SearchProductsTool(productRepo),
                new CheckInventoryTool(productRepo),
                new CreateOrderTool(productRepo, orderRepo),
                new TrackOrderTool(orderRepo),
                new CancelOrderTool(orderRepo, productRepo),
                new ProcessRefundTool(orderRepo),
                new RecommendProductsTool(productRepo),
                new OrderInsightsTool(orderRepo)
        ));
    }

    @Test
    public void overloadedSearchAndFuzzyMatcherSupportExpandedCatalog() {
        assertEquals(15, productRepo.findAll().size());

        List<Product> allElectronics = productRepo.search("Electronics", false);
        List<Product> inStockElectronics = productRepo.search("Electronics", true);
        assertEquals(5, allElectronics.size());
        assertEquals(4, inStockElectronics.size());

        List<Product> hoodieMatch = productRepo.search("blue runner hoodie");
        assertEquals(1, hoodieMatch.size());
        assertEquals("P102", hoodieMatch.get(0).getId());

        // Typo & synonym tolerance
        assertEquals("P101", productRepo.search("notbook").get(0).getId());
        assertEquals("P108", productRepo.search("calci").get(0).getId());
    }

    @Test
    public void createAndCancelOrderUpdatesInventoryAndAuditLog() throws Exception {
        Map<String, String> orderArgs = new LinkedHashMap<>();
        orderArgs.put("product_id", "P101");
        orderArgs.put("quantity", "3");

        ToolResult created = registry.run("create_order", orderArgs);
        String newOrderId = created.getData().get("order_id");
        assertEquals("10484", newOrderId);
        assertEquals(22, productRepo.findById("P101").get().getStock());

        ToolResult cancelled = registry.run("cancel_order",
                Collections.singletonMap("order_id", newOrderId));
        assertEquals("CANCELLED", cancelled.getData().get("status"));
        assertEquals(25, productRepo.findById("P101").get().getStock());
        assertEquals(2, registry.getAuditLog().size());
    }

    @Test
    public void promoPricingAndCreateOrderDiscountAreApplied() throws Exception {
        assertEquals(180.0, PromoPricing.computeDiscount(1798.0, "dsce10"), 0.001);
        assertEquals(50.0, PromoPricing.computeDiscount(1299.0, "CAMPUS50"), 0.001);
        assertEquals(0.0, PromoPricing.computeDiscount(120.0, "CAMPUS50"), 0.001);

        Map<String, String> args = new LinkedHashMap<>();
        args.put("product_id", "P102");
        args.put("quantity", "2");
        args.put("promo_code", "DSCE10");
        ToolResult created = registry.run("create_order", args);
        assertEquals("1618", created.getData().get("total_amount"));
        assertEquals("DSCE10", created.getData().get("promo_code"));
    }

    @Test
    public void recommendAndOrderInsightsToolsWorkAsExpected() throws Exception {
        Map<String, String> budgetArgs = new LinkedHashMap<>();
        budgetArgs.put("mode", "filter");
        budgetArgs.put("max_price", "500");
        ToolResult under500 = registry.run("recommend_products", budgetArgs);
        assertEquals("P115", under500.getData().get("top_product_id"));

        Map<String, String> compareArgs = new LinkedHashMap<>();
        compareArgs.put("mode", "compare");
        compareArgs.put("compare_a", "mouse");
        compareArgs.put("compare_b", "usb hub");
        ToolResult compared = registry.run("recommend_products", compareArgs);
        assertTrue(compared.getMessage().contains("saves Rs. 849"));

        ToolResult insightsBefore = registry.run("order_insights", Collections.emptyMap());
        assertEquals("2", insightsBefore.getData().get("active_orders"));
        assertEquals("1789", insightsBefore.getData().get("net_spend"));

        registry.run("process_refund", Collections.singletonMap("order_id", "10481"));
        ToolResult insightsAfter = registry.run("order_insights", Collections.emptyMap());
        assertEquals("1549", insightsAfter.getData().get("net_spend"));
    }

    @Test(expected = OutOfStockException.class)
    public void createOrderThrowsWhenOutOfStock() throws Exception {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("product_id", "P106");
        args.put("quantity", "1");
        registry.run("create_order", args);
    }

    @Test(expected = InvalidOrderStateException.class)
    public void cancelShippedOrderThrowsInvalidOrderState() throws Exception {
        registry.run("cancel_order", Collections.singletonMap("order_id", "10482"));
    }

    @Test(expected = InvalidToolInputException.class)
    public void unknownToolThrowsInvalidToolInput() throws Exception {
        registry.run("delete_database", Collections.emptyMap());
    }

    @Test(expected = OrderNotFoundException.class)
    public void missingOrderThrowsOrderNotFound() throws Exception {
        registry.run("track_order", Collections.singletonMap("order_id", "99999"));
    }

    @Test
    public void refundDeliveredOrderMarksRefunded() throws Exception {
        ToolResult res = registry.run("process_refund", Collections.singletonMap("order_id", "10481"));
        assertEquals("REFUNDED", res.getData().get("status"));
        assertEquals(OrderStatus.REFUNDED, orderRepo.findById("10481").get().getStatus());
        assertFalse(registry.getAllTools().isEmpty());
        assertTrue(res.getMessage().contains("240"));
    }
}
