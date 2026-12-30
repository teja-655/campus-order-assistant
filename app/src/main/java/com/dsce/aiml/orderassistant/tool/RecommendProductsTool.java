package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.repository.ProductRepository;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Recommends, filters by budget/category, sorts, or compares store products using Java Streams.
 */
public class RecommendProductsTool extends AbstractStoreTool {
    private final ProductRepository productRepository;

    public RecommendProductsTool(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public String name() {
        return "recommend_products";
    }

    @Override
    public String description() {
        return "Filters products by price budget/category, finds cheapest or top deals, or compares two products.";
    }

    @Override
    public ToolResult execute(Map<String, String> input) {
        String mode = optionalString(input, "mode", "filter").toLowerCase(Locale.ROOT);
        String category = optionalString(input, "category", "");
        String useCase = optionalString(input, "use_case", "").toLowerCase(Locale.ROOT);
        String compareA = optionalString(input, "compare_a", "");
        String compareB = optionalString(input, "compare_b", "");

        if ("compare".equals(mode) && !compareA.isEmpty() && !compareB.isEmpty()) {
            return buildComparison(compareA, compareB);
        }

        double maxPrice = parseDoubleSafe(optionalString(input, "max_price", ""), Double.MAX_VALUE);
        double minPrice = parseDoubleSafe(optionalString(input, "min_price", ""), 0.0);
        String sort = optionalString(input, "sort", "cheapest").toLowerCase(Locale.ROOT);
        boolean includeOutOfStock = "soldout".equals(mode);

        Comparator<Product> comparator = "expensive".equals(sort)
                ? Comparator.comparingDouble(Product::getPrice).reversed()
                : Comparator.comparingDouble(Product::getPrice);

        List<Product> filtered = productRepository.findAll().stream()
                .filter(p -> includeOutOfStock ? p.getStock() == 0 : p.getStock() > 0)
                .filter(p -> category.isEmpty() || p.getCategory().equalsIgnoreCase(category))
                .filter(p -> p.getPrice() >= minPrice && p.getPrice() <= maxPrice)
                .filter(p -> matchesUseCase(p, useCase))
                .sorted(comparator)
                .limit("cheapest".equals(mode) ? 3 : 6)
                .collect(Collectors.toList());

        Map<String, String> data = new LinkedHashMap<>();
        data.put("match_count", String.valueOf(filtered.size()));
        if (!filtered.isEmpty()) {
            data.put("top_product_id", filtered.get(0).getId());
            data.put("top_product_name", filtered.get(0).getName());
            data.put("all_product_ids", filtered.stream().map(Product::getId).collect(Collectors.joining(",")));
        }

        if (filtered.isEmpty()) {
            return new ToolResult(true, name(),
                    "No matching items found for those filters. Try widening your budget or browsing all categories.",
                    data);
        }

        String listText = filtered.stream()
                .map(p -> String.format(Locale.US,
                        "• %s (%s) — Rs. %.0f | %s\n  %s",
                        p.getName(), p.getId(), p.getPrice(),
                        p.getStock() > 0 ? (p.getStock() + " in stock") : "Sold Out",
                        p.getDescription()))
                .collect(Collectors.joining("\n"));
        return new ToolResult(true, name(), listText, data);
    }

    private ToolResult buildComparison(String queryA, String queryB) {
        Optional<Product> aOpt = productRepository.findFirstMatch(queryA);
        Optional<Product> bOpt = productRepository.findFirstMatch(queryB);
        Map<String, String> data = new LinkedHashMap<>();

        if (!aOpt.isPresent() || !bOpt.isPresent()) {
            data.put("match_count", "0");
            return new ToolResult(true, name(),
                    "I need two valid catalog items to compare (for example: 'compare mouse and usb hub').",
                    data);
        }

        Product a = aOpt.get();
        Product b = bOpt.get();
        data.put("match_count", "2");
        data.put("top_product_id", a.getPrice() <= b.getPrice() ? a.getId() : b.getId());
        data.put("product_a", a.getName());
        data.put("product_b", b.getName());

        double diff = Math.abs(a.getPrice() - b.getPrice());
        String cheaper = a.getPrice() <= b.getPrice() ? a.getName() : b.getName();

        String msg = String.format(Locale.US,
                "Side-by-side comparison:\n"
                        + "• %s (%s): Rs. %.0f | %s | %s\n"
                        + "• %s (%s): Rs. %.0f | %s | %s\n"
                        + "Summary: %s saves Rs. %.0f.",
                a.getName(), a.getCategory(), a.getPrice(),
                a.getStock() > 0 ? (a.getStock() + " in stock") : "Sold Out", a.getDescription(),
                b.getName(), b.getCategory(), b.getPrice(),
                b.getStock() > 0 ? (b.getStock() + " in stock") : "Sold Out", b.getDescription(),
                cheaper, diff);
        return new ToolResult(true, name(), msg, data);
    }

    private boolean matchesUseCase(Product p, String useCase) {
        if (useCase.isEmpty()) {
            return true;
        }
        String text = (p.getName() + " " + p.getCategory() + " " + p.getDescription()).toLowerCase(Locale.ROOT);
        if ("lab".equals(useCase) || "study".equals(useCase) || "exam".equals(useCase)) {
            return p.getCategory().equalsIgnoreCase("Stationery")
                    || p.getCategory().equalsIgnoreCase("Books")
                    || text.contains("calculator")
                    || text.contains("stand");
        }
        if ("gift".equals(useCase)) {
            return p.getPrice() <= 900;
        }
        return text.contains(useCase);
    }

    private double parseDoubleSafe(String value, double fallback) {
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
