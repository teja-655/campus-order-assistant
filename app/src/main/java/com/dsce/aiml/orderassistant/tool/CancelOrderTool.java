package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.InvalidOrderStateException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.OrderRepository;
import com.dsce.aiml.orderassistant.repository.ProductRepository;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cancels an unshipped (PLACED) order and restores stock back to inventory.
 */
public class CancelOrderTool extends AbstractStoreTool {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public CancelOrderTool(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    @Override
    public String name() {
        return "cancel_order";
    }

    @Override
    public String description() {
        return "Cancels an order that has not shipped yet and restores stock.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) throws AssistantException {
        String orderId = requireNonBlank(input, "order_id");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("No order found with ID #" + orderId));

        if (!order.canCancel()) {
            throw new InvalidOrderStateException("Order #" + orderId + " cannot be cancelled because its status is "
                    + order.getStatus().name() + ". Once shipped or delivered, please use return/refund instead.");
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        productRepository.findById(order.getProductId()).ifPresent(product -> {
            try {
                productRepository.updateStock(product.getId(), product.getStock() + order.getQuantity());
            } catch (OrderNotFoundException ignored) {
            }
        });

        Map<String, String> data = new LinkedHashMap<>();
        data.put("order_id", order.getOrderId());
        data.put("status", order.getStatus().name());
        data.put("restored_quantity", String.valueOf(order.getQuantity()));

        return new ToolResult(true, name(),
                "Order #" + order.getOrderId() + " (" + order.getProductName()
                        + ") has been cancelled and stock has been restored.",
                data);
    }
}
