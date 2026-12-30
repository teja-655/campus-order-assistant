package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.OrderRepository;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Tracks current order status and expected delivery date.
 */
public class TrackOrderTool extends AbstractStoreTool {
    private final OrderRepository orderRepository;

    public TrackOrderTool(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public String name() {
        return "track_order";
    }

    @Override
    public String description() {
        return "Retrieves the live status and delivery ETA for an order ID.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) throws AssistantException {
        String orderId = requireNonBlank(input, "order_id");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("No order found with ID #" + orderId));

        Map<String, String> data = new LinkedHashMap<>();
        data.put("order_id", order.getOrderId());
        data.put("product_name", order.getProductName());
        data.put("quantity", String.valueOf(order.getQuantity()));
        data.put("total_amount", String.format(Locale.US, "%.0f", order.getTotalAmount()));
        data.put("status", order.getStatus().name());
        data.put("created_date", order.getCreatedDate());
        data.put("eta", order.getExpectedDeliveryDate());
        data.put("can_cancel", String.valueOf(order.canCancel()));
        data.put("can_refund", String.valueOf(order.canRefund()));

        String message = String.format(Locale.US,
                "Order #%s (%dx %s, Rs. %.0f) is currently %s. Placed on %s, ETA: %s.",
                order.getOrderId(), order.getQuantity(), order.getProductName(),
                order.getTotalAmount(), order.getStatus().name(),
                order.getCreatedDate(), order.getExpectedDeliveryDate());
        return new ToolResult(true, name(), message, data);
    }
}
