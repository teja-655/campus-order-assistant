package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.InvalidOrderStateException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.OrderRepository;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Processes a refund for a cancelled or delivered order.
 */
public class ProcessRefundTool extends AbstractStoreTool {
    private final OrderRepository orderRepository;

    public ProcessRefundTool(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public String name() {
        return "process_refund";
    }

    @Override
    public String description() {
        return "Issues a refund for a cancelled or delivered order.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) throws AssistantException {
        String orderId = requireNonBlank(input, "order_id");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("No order found with ID #" + orderId));

        if (!order.canRefund()) {
            if (order.getStatus() == OrderStatus.PLACED) {
                throw new InvalidOrderStateException("Order #" + orderId
                        + " is still PLACED. Cancel the order first before requesting a refund.");
            }
            if (order.getStatus() == OrderStatus.SHIPPED) {
                throw new InvalidOrderStateException("Order #" + orderId
                        + " is currently SHIPPED. Return & refund can be requested after delivery.");
            }
            throw new InvalidOrderStateException("Order #" + orderId + " has already been refunded.");
        }

        order.setStatus(OrderStatus.REFUNDED);
        orderRepository.save(order);

        Map<String, String> data = new LinkedHashMap<>();
        data.put("order_id", order.getOrderId());
        data.put("status", order.getStatus().name());
        data.put("refund_amount", String.format(Locale.US, "%.0f", order.getTotalAmount()));

        String message = String.format(Locale.US,
                "Refund of Rs. %.0f processed for Order #%s (%s). Status updated to REFUNDED.",
                order.getTotalAmount(), order.getOrderId(), order.getProductName());
        return new ToolResult(true, name(), message, data);
    }
}
