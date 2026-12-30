package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.exception.OutOfStockException;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.OrderRepository;
import com.dsce.aiml.orderassistant.repository.ProductRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Places a confirmed order, applies optional student promo code, and deducts stock.
 */
public class CreateOrderTool extends AbstractStoreTool {
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public CreateOrderTool(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public String name() {
        return "create_order";
    }

    @Override
    public String description() {
        return "Places a new order after customer confirmation and deducts inventory.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) throws AssistantException {
        String key = requireNonBlank(input, "product_id");
        int quantity = parsePositiveInt(input, "quantity", 1);
        String promoCode = PromoPricing.normalizeCode(optionalString(input, "promo_code", ""));

        Product product = productRepository.findFirstMatch(key)
                .orElseThrow(() -> new OrderNotFoundException("Product not found: " + key));

        if (!product.isInStock(quantity)) {
            throw new OutOfStockException(product.getName(), product.getStock(), quantity);
        }

        productRepository.updateStock(product.getId(), product.getStock() - quantity);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Date now = new Date();
        String createdDate = dateFormat.format(now);
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.DAY_OF_MONTH, 3);
        String eta = dateFormat.format(cal.getTime());

        double subtotal = product.getPrice() * quantity;
        double discount = PromoPricing.computeDiscount(subtotal, promoCode);
        double finalTotal = Math.max(0, subtotal - discount);
        String appliedCode = discount > 0 ? promoCode : "";

        String orderId = orderRepository.nextOrderId();
        Order order = new Order(orderId, product.getId(), product.getName(),
                quantity, product.getPrice(), finalTotal, appliedCode,
                OrderStatus.PLACED, createdDate, eta);
        orderRepository.save(order);

        Map<String, String> data = new LinkedHashMap<>();
        data.put("order_id", order.getOrderId());
        data.put("product_id", order.getProductId());
        data.put("product_name", order.getProductName());
        data.put("quantity", String.valueOf(order.getQuantity()));
        data.put("total_amount", String.format(Locale.US, "%.0f", order.getTotalAmount()));
        data.put("promo_code", appliedCode);
        data.put("discount", String.format(Locale.US, "%.0f", discount));
        data.put("status", order.getStatus().name());
        data.put("eta", eta);

        String promoNote = discount > 0
                ? String.format(Locale.US, " (Saved Rs. %.0f with %s)", discount, appliedCode)
                : "";
        String message = String.format(Locale.US,
                "Order #%s is confirmed! %dx %s — Total: Rs. %.0f%s. Estimated delivery: %s.",
                order.getOrderId(), order.getQuantity(), order.getProductName(),
                order.getTotalAmount(), promoNote, eta);
        return new ToolResult(true, name(), message, data);
    }
}
