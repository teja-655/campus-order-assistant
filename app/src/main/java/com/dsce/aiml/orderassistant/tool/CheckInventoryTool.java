package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.OrderNotFoundException;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.ProductRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Checks real-time stock, unit price, promo discounts, and order total.
 */
public class CheckInventoryTool extends AbstractStoreTool {
    private final ProductRepository productRepository;

    public CheckInventoryTool(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public String name() {
        return "check_inventory";
    }

    @Override
    public String description() {
        return "Checks available stock and computes total cost (with optional promo code) for a product and quantity.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) throws AssistantException {
        String key = optionalString(input, "product_id", optionalString(input, "product", ""));
        if (key.isEmpty()) {
            requireNonBlank(input, "product_id");
        }
        int quantity = parsePositiveInt(input, "quantity", 1);
        String promoCode = PromoPricing.normalizeCode(optionalString(input, "promo_code", ""));

        Product product = productRepository.findFirstMatch(key)
                .orElseThrow(() -> new OrderNotFoundException("No product found matching: " + key));

        boolean inStock = product.isInStock(quantity);
        double subtotal = product.getPrice() * quantity;
        double discount = PromoPricing.computeDiscount(subtotal, promoCode);
        double totalAmount = Math.max(0, subtotal - discount);

        Map<String, String> data = new LinkedHashMap<>();
        data.put("product_id", product.getId());
        data.put("product_name", product.getName());
        data.put("category", product.getCategory());
        data.put("description", product.getDescription());
        data.put("unit_price", String.format(Locale.US, "%.0f", product.getPrice()));
        data.put("stock", String.valueOf(product.getStock()));
        data.put("quantity", String.valueOf(quantity));
        data.put("subtotal", String.format(Locale.US, "%.0f", subtotal));
        data.put("discount", String.format(Locale.US, "%.0f", discount));
        data.put("promo_code", discount > 0 ? promoCode : "");
        data.put("total_amount", String.format(Locale.US, "%.0f", totalAmount));
        data.put("in_stock", String.valueOf(inStock));

        if (!inStock) {
            List<Product> alternatives = productRepository.findAlternatives(product.getCategory(), product.getId());
            String altSummary = alternatives.stream()
                    .map(p -> p.getName() + " (Rs. " + (int) p.getPrice() + ", Stock: " + p.getStock() + ")")
                    .collect(Collectors.joining("; "));
            data.put("alternatives", altSummary);
            String msg = String.format(Locale.US,
                    "%s is unavailable for qty %d (available stock: %d).%s",
                    product.getName(), quantity, product.getStock(),
                    altSummary.isEmpty() ? "" : " Available alternatives: " + altSummary);
            return new ToolResult(true, name(), msg, data);
        }

        String promoNote = discount > 0
                ? String.format(Locale.US, " | Promo %s: -Rs. %.0f -> Final Rs. %.0f", promoCode, discount, totalAmount)
                : "";
        String msg = String.format(Locale.US,
                "%s (%s): %d in stock. %d unit(s) x Rs. %.0f = Rs. %.0f%s.",
                product.getName(), product.getId(), product.getStock(),
                quantity, product.getPrice(), subtotal, promoNote);
        return new ToolResult(true, name(), msg, data);
    }
}
