package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.ProductRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Finds products in the store catalog matching a text query.
 */
public class SearchProductsTool extends AbstractStoreTool {
    private final ProductRepository productRepository;

    public SearchProductsTool(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public String name() {
        return "search_products";
    }

    @Override
    public String description() {
        return "Searches the campus store catalog by keyword, category, or product ID.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) {
        String query = optionalString(input, "query", "");
        boolean onlyInStock = "true".equalsIgnoreCase(optionalString(input, "in_stock_only", "false"));

        List<Product> matches = productRepository.search(query, onlyInStock);
        Map<String, String> data = new LinkedHashMap<>();
        data.put("query", query);
        data.put("match_count", String.valueOf(matches.size()));

        if (matches.isEmpty()) {
            return new ToolResult(true, name(), "No products matched '" + query + "'.", data);
        }

        Product top = matches.get(0);
        data.put("top_product_id", top.getId());
        data.put("top_product_name", top.getName());
        data.put("top_product_price", String.format(Locale.US, "%.0f", top.getPrice()));
        data.put("top_product_stock", String.valueOf(top.getStock()));
        data.put("top_product_desc", top.getDescription());
        data.put("all_product_ids", matches.stream().map(Product::getId).collect(Collectors.joining(",")));

        String formatted = matches.stream()
                .map(p -> String.format(Locale.US, "• %s (%s) — Rs. %.0f | %s",
                        p.getName(), p.getId(), p.getPrice(),
                        p.getStock() > 0 ? (p.getStock() + " in stock") : "Sold Out"))
                .collect(Collectors.joining("\n"));
        return new ToolResult(true, name(), formatted, data);
    }
}
