package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.OrderRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Summarizes customer order history, active shipments, spending, and eligible actions.
 */
public class OrderInsightsTool extends AbstractStoreTool {
    private final OrderRepository orderRepository;

    public OrderInsightsTool(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public String name() {
        return "order_insights";
    }

    @Override
    public String description() {
        return "Lists order history, total spend, and orders eligible for cancellation or refund.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) {
        String filter = optionalString(input, "filter", "all").toLowerCase(Locale.ROOT);
        List<Order> all = orderRepository.findAll();

        List<Order> matching = all.stream()
                .filter(o -> {
                    if ("cancellable".equals(filter)) return o.canCancel();
                    if ("refundable".equals(filter)) return o.canRefund();
                    if ("active".equals(filter)) return o.isInProgress();
                    if ("delivered".equals(filter)) return o.getStatus() == OrderStatus.DELIVERED;
                    return true;
                })
                .collect(Collectors.toList());

        long activeCount = all.stream().filter(Order::isInProgress).count();
        double netSpend = all.stream()
                .filter(Order::countsTowardSpend)
                .mapToDouble(Order::getTotalAmount)
                .sum();

        Map<String, String> data = new LinkedHashMap<>();
        data.put("total_orders", String.valueOf(all.size()));
        data.put("active_orders", String.valueOf(activeCount));
        data.put("matching_count", String.valueOf(matching.size()));
        data.put("net_spend", String.format(Locale.US, "%.0f", netSpend));
        if (!matching.isEmpty()) {
            data.put("order_id", matching.get(0).getOrderId());
        }

        if (matching.isEmpty()) {
            return new ToolResult(true, name(),
                    "No orders match '" + filter + "'. You currently have " + all.size()
                            + " total order(s) (net spend: Rs. " + (int) netSpend + ").",
                    data);
        }

        String rows = matching.stream()
                .map(o -> "• " + o.formatSummary())
                .collect(Collectors.joining("\n"));

        String header = String.format(Locale.US,
                "Order Summary — %d active | Net Spend: Rs. %.0f\n",
                activeCount, netSpend);
        return new ToolResult(true, name(), header + rows, data);
    }
}
