package com.dsce.aiml.orderassistant.agent;

import com.dsce.aiml.orderassistant.model.PendingAction;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.tool.PromoPricing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rich, conversational offline natural-language planner supporting multi-step tool calling,
 * fuzzy queries, budget recommendations, product comparisons, promo codes, order insights,
 * context memory, and confirmation guardrails.
 */
public class OfflineToolPlanner implements ToolPlanner {
    private enum Intent {
        GREETING,
        SMALL_TALK,
        POLICY_QA,
        PROMO_INFO,
        HELP,
        COMPARE_PRODUCTS,
        RECOMMEND,
        PRODUCT_INFO,
        CATALOG_BROWSE,
        CHECK_STOCK,
        PLACE_ORDER,
        ORDER_INSIGHTS,
        TRACK_ORDER,
        CANCEL_ORDER,
        PROCESS_REFUND,
        UNKNOWN
    }

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("\\b(\\d{4,6})\\b");
    private static final Pattern SMALL_QUANTITY_PATTERN =
            Pattern.compile("(?<![A-Za-z0-9-])([1-9][0-9]?)(?![A-Za-z0-9-])");
    private static final Pattern BUDGET_PATTERN =
            Pattern.compile("\\b(?:under|below|less than|within|budget|max|upto|up to)\\s*(?:rs\\.?|inr)?\\s*(\\d{2,5})\\b");
    private static final Pattern MIN_BUDGET_PATTERN =
            Pattern.compile("\\b(?:above|over|more than|min|from)\\s*(?:rs\\.?|inr)?\\s*(\\d{2,5})\\b");

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "please", "pls", "can", "could", "you", "i", "want", "to", "need", "like",
            "would", "place", "an", "order", "for", "buy", "get", "me", "a", "the", "of",
            "units", "unit", "piece", "pieces", "search", "find", "show", "list", "browse",
            "check", "stock", "availability", "available", "price", "cost", "how", "much",
            "is", "are", "in", "catalog", "catalogue", "products", "product", "items",
            "item", "store", "all", "one", "two", "three", "four", "five", "with", "using",
            "use", "apply", "promo", "coupon", "code", "discount", "dsce10", "campus50",
            "tell", "about", "details", "detail", "describe", "info", "on", "what",
            "it", "that", "those", "this", "some"
    ));

    private static final Set<String> AFFIRMATIVE_WORDS = new HashSet<>(Arrays.asList(
            "yes", "y", "confirm", "yes confirm", "proceed", "ok", "okay", "sure",
            "do it", "approve", "go ahead", "place it"
    ));

    private static final Set<String> NEGATIVE_WORDS = new HashSet<>(Arrays.asList(
            "no", "n", "nope", "cancel", "abort", "stop", "don't", "dont", "nevermind", "never mind"
    ));

    private static final List<String> CATEGORIES = Arrays.asList(
            "Stationery", "Apparel", "Electronics", "Books", "Accessories"
    );

    @Override
    public PlanStep planNext(String userMessage,
                             List<ToolResult> observations,
                             PendingAction pendingAction,
                             String lastOrderId) {
        return planNext(userMessage, observations, pendingAction, lastOrderId, null);
    }

    @Override
    public PlanStep planNext(String userMessage,
                             List<ToolResult> observations,
                             PendingAction pendingAction,
                             String lastOrderId,
                             String lastProductId) {
        String cleaned = userMessage == null ? "" : userMessage.trim();
        if (cleaned.isEmpty()) {
            return PlanStep.reply(
                    "Type anything to get started — for example 'recommend items for Java lab', 'compare mouse and hub', or 'order 2 notebooks'.",
                    Arrays.asList("Show Catalog", "Items under Rs. 500", "Show My Orders"));
        }

        String lower = cleaned.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s-]", " ").trim();

        // Handle pending guardrail confirmation first
        if (pendingAction != null) {
            if (observations.isEmpty()) {
                if (isAffirmative(lower)) {
                    return PlanStep.callTool(
                            new ToolCall(pendingAction.getToolName(), pendingAction.getParameters()));
                }
                if (isNegative(lower) && !ORDER_ID_PATTERN.matcher(lower).find()) {
                    return PlanStep.reply(
                            "No problem — cancelled that action. Nothing was charged or modified. What would you like to do next?",
                            Arrays.asList("Show Catalog", "Items under Rs. 500", "Show My Orders"));
                }
            } else if (isAffirmative(lower)) {
                ToolResult last = observations.get(observations.size() - 1);
                String orderId = last.getData().get("order_id");
                List<String> chips = orderId != null
                        ? Arrays.asList("Track order " + orderId, "Show My Orders", "Items under Rs. 500")
                        : Arrays.asList("Show Catalog", "Show My Orders");
                return PlanStep.reply(last.getMessage(), chips);
            }
        }

        Intent intent = detectIntent(lower);

        if (observations.isEmpty()) {
            return planInitialStep(intent, cleaned, lower, lastOrderId, lastProductId);
        }

        if (observations.size() == 1) {
            return planAfterFirstObservation(intent, cleaned, lower, observations.get(0));
        }

        return planAfterSecondObservation(intent, observations.get(1));
    }

    private PlanStep planInitialStep(Intent intent,
                                     String raw,
                                     String lower,
                                     String lastOrderId,
                                     String lastProductId) {
        switch (intent) {
            case GREETING:
                return PlanStep.reply(
                        "Hey there! Welcome to the DSCE Campus Store AI.\n"
                                + "I can help you discover essentials, compare products, apply student promo codes (DSCE10), "
                                + "place orders, and track or cancel deliveries.\n\n"
                                + "Try asking something like \"items under 500\" or \"recommend for Java lab\"!",
                        Arrays.asList("Recommend for Java Lab", "Items under Rs. 500", "Compare Mouse vs Hub", "Show My Orders"));
            case SMALL_TALK:
                if (lower.contains("thank") || lower.contains("thx")) {
                    return PlanStep.reply(
                            "You're very welcome! Let me know anytime you want to check stock, place an order, or track a delivery.",
                            Arrays.asList("Show Catalog", "Show My Orders", "Active Promo Codes"));
                }
                if (lower.contains("bye") || lower.contains("see you")) {
                    return PlanStep.reply(
                            "See you around campus! Your saved items and orders remain safely stored in SQLite.",
                            Arrays.asList("Show My Orders", "Show Catalog"));
                }
                return PlanStep.reply(
                        "I'm doing great and ready to help! I am your DSCE Campus Store Assistant powered by 8 modular Java OOP tools.\n"
                                + "Ask me to filter by budget, compare items, check real-time stock, place orders with promo codes, or inspect your order history.",
                        Arrays.asList("Show Catalog", "Cheapest Items", "Compare Mouse vs Hub", "Show My Orders"));
            case POLICY_QA:
                return PlanStep.reply(
                        "Here is how our Campus Store policies work:\n"
                                + "• Delivery: 3 days to DSCE Campus Pickup / Hostel desk.\n"
                                + "• Cancellation: Orders in PLACED status can be cancelled anytime, and stock is automatically restored.\n"
                                + "• Shipped Orders: Once SHIPPED, orders cannot be cancelled mid-transit — request a return/refund after delivery.\n"
                                + "• Refunds: Instant refund processing for any CANCELLED or DELIVERED order.",
                        Arrays.asList("Show My Orders", "Track 10482", "Cancel 10483"));
            case PROMO_INFO:
                return PlanStep.reply(
                        "Active DSCE Student Promo Codes:\n"
                                + "• DSCE10 — Get 10% off on any campus item (no minimum spend).\n"
                                + "• CAMPUS50 — Get Rs. 50 flat off on orders of Rs. 500 or more.\n\n"
                                + "Just include the code when ordering, e.g. \"Order 2 hoodies with DSCE10\"!",
                        Arrays.asList("Order 2 Hoodies with DSCE10", "Order Calculator with CAMPUS50", "Show Catalog"));
            case HELP:
                return PlanStep.reply(
                        "Here is everything I can do for you:\n"
                                + "• Smart Search & Budget: \"Items under 500\", \"Cheapest electronics\", \"Recommend for lab\"\n"
                                + "• Side-by-Side Compare: \"Compare mouse and usb hub\"\n"
                                + "• Place Orders + Promos: \"Order 2 hoodies with DSCE10\"\n"
                                + "• Order Insights: \"Show my orders\", \"How much did I spend?\"\n"
                                + "• Track, Cancel & Refund: \"Track 10482\", \"Cancel 10483\", \"Refund 10481\"",
                        Arrays.asList("Items under Rs. 500", "Compare Mouse vs Hub", "Show My Orders", "Active Promo Codes"));
            case COMPARE_PRODUCTS: {
                String[] pair = extractComparePair(lower);
                Map<String, String> args = new LinkedHashMap<>();
                args.put("mode", "compare");
                args.put("compare_a", pair[0]);
                args.put("compare_b", pair[1]);
                return PlanStep.callTool(new ToolCall("recommend_products", args));
            }
            case RECOMMEND: {
                Map<String, String> args = buildRecommendArgs(lower);
                return PlanStep.callTool(new ToolCall("recommend_products", args));
            }
            case ORDER_INSIGHTS: {
                Map<String, String> args = new LinkedHashMap<>();
                if (lower.contains("cancel")) args.put("filter", "cancellable");
                else if (lower.contains("refund")) args.put("filter", "refundable");
                else if (lower.contains("active")) args.put("filter", "active");
                else if (lower.contains("delivered")) args.put("filter", "delivered");
                else args.put("filter", "all");
                return PlanStep.callTool(new ToolCall("order_insights", args));
            }
            case PRODUCT_INFO:
            case CATALOG_BROWSE: {
                String query = extractProductQuery(raw);
                if (query.isEmpty() && intent == Intent.PRODUCT_INFO && lastProductId != null) {
                    query = lastProductId;
                }
                Map<String, String> args = new LinkedHashMap<>();
                args.put("query", query);
                return PlanStep.callTool(new ToolCall("search_products", args));
            }
            case CHECK_STOCK:
            case PLACE_ORDER: {
                String query = extractProductQuery(raw);
                if (query.isEmpty() && lastProductId != null && hasPronounReference(lower)) {
                    query = lastProductId;
                }
                if (query.isEmpty()) {
                    return PlanStep.reply(
                            "Which item would you like to check or order? Here are quick ideas, or type any product name.",
                            Arrays.asList("Show Catalog", "Order 2 Notebooks", "Order Calculator", "Order Canvas Tote"));
                }
                Map<String, String> args = new LinkedHashMap<>();
                args.put("query", query);
                return PlanStep.callTool(new ToolCall("search_products", args));
            }
            case TRACK_ORDER:
            case CANCEL_ORDER:
            case PROCESS_REFUND: {
                String orderId = extractOrderId(raw, lastOrderId);
                if (orderId == null) {
                    return PlanStep.reply(
                            "Please share an order ID (for example: 10481, 10482, or 10483), or ask me to \"Show My Orders\" first.",
                            Arrays.asList("Show My Orders", "Track 10482", "Cancel 10483", "Refund 10481"));
                }
                Map<String, String> args = new LinkedHashMap<>();
                args.put("order_id", orderId);
                return PlanStep.callTool(new ToolCall("track_order", args));
            }
            default:
                return PlanStep.reply(
                        "I wasn't sure which item or order you meant. You can browse items, filter by budget (\"under 500\"), compare products, or track orders!",
                        Arrays.asList("Show Catalog", "Items under Rs. 500", "Recommend for Java Lab", "Show My Orders"));
        }
    }

    private PlanStep planAfterFirstObservation(Intent intent, String raw, String lower, ToolResult obs) {
        if ("recommend_products".equals(obs.getToolName())) {
            int count = parseIntSafe(obs.getData().get("match_count"), 0);
            if (count == 0) {
                return PlanStep.reply(obs.getMessage(),
                        Arrays.asList("Show Catalog", "Items under Rs. 1000", "Cheapest Items"));
            }
            List<String> chips = new ArrayList<>();
            String topName = obs.getData().get("top_product_name");
            String prodA = obs.getData().get("product_a");
            String prodB = obs.getData().get("product_b");
            if (prodA != null && prodB != null) {
                chips.add("Order " + prodA);
                chips.add("Order " + prodB);
                chips.add("Show Catalog");
            } else if (topName != null) {
                chips.add("Order " + topName);
                chips.add("Tell me about " + topName);
                chips.add("Show Catalog");
            }
            String intro = "compare".equals(obs.getData().get("mode")) || obs.getMessage().startsWith("Side-by-side")
                    ? ""
                    : "Here are the best matches from our DSCE Campus Store:\n\n";
            return PlanStep.reply(intro + obs.getMessage(), chips);
        }

        if ("order_insights".equals(obs.getToolName())) {
            return PlanStep.reply(obs.getMessage(),
                    Arrays.asList("Track 10482", "Cancel 10483", "Refund 10481", "Show Catalog"));
        }

        if ("search_products".equals(obs.getToolName())) {
            int matchCount = parseIntSafe(obs.getData().get("match_count"), 0);
            if (matchCount == 0) {
                String query = obs.getData().get("query");
                return PlanStep.reply(
                        "I couldn't find anything matching '" + query
                                + "' in the campus store. Want to browse all 15 items or filter by budget?",
                        Arrays.asList("Show Catalog", "Items under Rs. 500", "Recommend for Java Lab"));
            }
            String topId = obs.getData().get("top_product_id");
            String topName = obs.getData().get("top_product_name");
            if (intent == Intent.PRODUCT_INFO) {
                String info = String.format(Locale.US,
                        "%s (%s)\nPrice: Rs. %s | Stock: %s\nDetails: %s\n\nTip: Use code DSCE10 for 10%% student discount!",
                        topName, topId,
                        obs.getData().get("top_product_price"),
                        obs.getData().get("top_product_stock"),
                        obs.getData().get("top_product_desc"));
                return PlanStep.reply(info,
                        Arrays.asList("Order 1 " + topName, "Order 2 " + topName + " with DSCE10", "Show Catalog"));
            }
            if (intent == Intent.CATALOG_BROWSE) {
                List<String> chips = new ArrayList<>();
                if (topName != null) {
                    chips.add("Order " + topName);
                    chips.add("Tell me about " + topName);
                }
                chips.add("Items under Rs. 500");
                return PlanStep.reply(
                        "Found " + matchCount + " item(s) in our Campus Store:\n\n" + obs.getMessage(),
                        chips);
            }
            int qty = extractQuantity(lower);
            String promoCode = extractPromoCode(lower);
            Map<String, String> args = new LinkedHashMap<>();
            args.put("product_id", topId);
            args.put("quantity", String.valueOf(qty));
            if (!promoCode.isEmpty()) {
                args.put("promo_code", promoCode);
            }
            return PlanStep.callTool(new ToolCall("check_inventory", args));
        }

        if ("track_order".equals(obs.getToolName())) {
            String orderId = obs.getData().get("order_id");
            String productName = obs.getData().get("product_name");
            String status = obs.getData().get("status");
            String total = obs.getData().get("total_amount");

            if (intent == Intent.TRACK_ORDER) {
                List<String> chips = new ArrayList<>();
                if ("true".equals(obs.getData().get("can_cancel"))) chips.add("Cancel " + orderId);
                if ("true".equals(obs.getData().get("can_refund"))) chips.add("Refund " + orderId);
                chips.add("Show My Orders");
                return PlanStep.reply(obs.getMessage(), chips);
            }

            if (intent == Intent.CANCEL_ORDER) {
                if ("true".equals(obs.getData().get("can_cancel"))) {
                    Map<String, String> args = new LinkedHashMap<>();
                    args.put("order_id", orderId);
                    PendingAction pending = new PendingAction(
                            PendingAction.ActionType.CANCEL_ORDER,
                            "cancel_order",
                            args,
                            "Order #" + orderId + " (" + productName
                                    + ") is currently PLACED. Confirm cancelling this order and restoring stock?");
                    return PlanStep.askConfirmation(pending);
                }
                return PlanStep.reply(
                        "Order #" + orderId + " is already " + status
                                + " and cannot be cancelled after shipping. You can request a return or refund instead.",
                        Arrays.asList("Show My Orders", "Refund 10481", "Show Catalog"));
            }

            if (intent == Intent.PROCESS_REFUND) {
                if ("true".equals(obs.getData().get("can_refund"))) {
                    Map<String, String> args = new LinkedHashMap<>();
                    args.put("order_id", orderId);
                    PendingAction pending = new PendingAction(
                            PendingAction.ActionType.PROCESS_REFUND,
                            "process_refund",
                            args,
                            "Order #" + orderId + " (" + productName + ", Rs. " + total
                                    + ") is eligible for refund. Confirm issuing Rs. " + total + " refund?");
                    return PlanStep.askConfirmation(pending);
                }
                if ("PLACED".equals(status)) {
                    return PlanStep.reply(
                            "Order #" + orderId + " is still PLACED and not yet cancelled. Cancel the order first before requesting a refund.",
                            Arrays.asList("Cancel " + orderId, "Show My Orders"));
                }
                if ("SHIPPED".equals(status)) {
                    return PlanStep.reply(
                            "Order #" + orderId + " is currently in transit (SHIPPED). A return and refund can be requested once delivered.",
                            Arrays.asList("Track " + orderId, "Show My Orders"));
                }
                return PlanStep.reply("Order #" + orderId + " has already been refunded.",
                        Arrays.asList("Show My Orders", "Show Catalog"));
            }
        }

        return PlanStep.reply(obs.getMessage());
    }

    private PlanStep planAfterSecondObservation(Intent intent, ToolResult obs) {
        if ("check_inventory".equals(obs.getToolName())) {
            if (intent == Intent.CHECK_STOCK) {
                String name = obs.getData().get("product_name");
                return PlanStep.reply(obs.getMessage(),
                        Arrays.asList("Order 1 " + name, "Order 2 " + name + " with DSCE10", "Show Catalog"));
            }
            if ("true".equals(obs.getData().get("in_stock"))) {
                String productId = obs.getData().get("product_id");
                String productName = obs.getData().get("product_name");
                String qty = obs.getData().get("quantity");
                String stock = obs.getData().get("stock");
                String total = obs.getData().get("total_amount");
                String promoCode = obs.getData().get("promo_code");
                String discount = obs.getData().get("discount");

                Map<String, String> args = new LinkedHashMap<>();
                args.put("product_id", productId);
                args.put("quantity", qty);
                if (promoCode != null && !promoCode.isEmpty()) {
                    args.put("promo_code", promoCode);
                }

                String promoText = (promoCode != null && !promoCode.isEmpty())
                        ? " (Saved Rs. " + discount + " with " + promoCode + ")"
                        : "";
                PendingAction pending = new PendingAction(
                        PendingAction.ActionType.PLACE_ORDER,
                        "create_order",
                        args,
                        "Found " + productName + " (" + stock + " in stock).\nTotal for "
                                + qty + " unit(s) is Rs. " + total + promoText + ". Confirm placing this order?");
                return PlanStep.askConfirmation(pending);
            }
            return PlanStep.reply(obs.getMessage() + " No order was placed.",
                    Arrays.asList("Items under Rs. 1000", "Order Wireless Optical Mouse", "Show Catalog"));
        }
        return PlanStep.reply(obs.getMessage());
    }

    private Intent detectIntent(String lower) {
        if (lower.equals("hi") || lower.equals("hello") || lower.equals("hey") || lower.equals("helo")
                || lower.equals("hii") || lower.startsWith("hi ") || lower.startsWith("hello ")
                || lower.startsWith("hey ") || lower.startsWith("good morning")
                || lower.startsWith("good afternoon") || lower.startsWith("good evening")) {
            return Intent.GREETING;
        }
        if (lower.contains("how are you") || lower.contains("who are you") || lower.contains("what are you")
                || lower.contains("thank") || lower.contains("thx") || lower.equals("bye")
                || lower.startsWith("bye ") || lower.contains("goodbye") || lower.equals("nice")
                || lower.equals("cool") || lower.equals("awesome")) {
            return Intent.SMALL_TALK;
        }
        if (lower.contains("policy") || lower.contains("how does cancel") || lower.contains("how to cancel")
                || lower.contains("how to refund") || lower.contains("delivery time")
                || lower.contains("shipping time")) {
            return Intent.POLICY_QA;
        }
        if ((lower.contains("promo") || lower.contains("coupon") || lower.contains("discount") || lower.contains("offer"))
                && !lower.contains("order") && !lower.contains("buy")) {
            return Intent.PROMO_INFO;
        }
        if (lower.equals("help") || lower.contains("what can you do") || lower.contains("commands")) {
            return Intent.HELP;
        }
        if (lower.contains("my orders") || lower.contains("all orders") || lower.contains("order history")
                || lower.contains("show orders") || lower.contains("how much did i spend")
                || lower.contains("total spent") || lower.contains("active orders")
                || lower.contains("which orders")) {
            return Intent.ORDER_INSIGHTS;
        }
        if (lower.contains("cancel") || lower.contains("cancle")) {
            return Intent.CANCEL_ORDER;
        }
        if (lower.contains("refund") || lower.contains("refnd") || lower.contains("return")
                || lower.contains("money back")) {
            return Intent.PROCESS_REFUND;
        }
        if (lower.contains("track") || lower.contains("trak") || lower.contains("status")
                || lower.contains("where") || lower.contains("eta") || lower.contains("delivery")
                || lower.startsWith("check order")) {
            return Intent.TRACK_ORDER;
        }
        if (lower.contains("compare") || lower.contains(" vs ") || lower.contains("versus")
                || lower.contains("difference between")) {
            return Intent.COMPARE_PRODUCTS;
        }
        if (lower.contains("order") || lower.contains("buy") || lower.contains("purchase")
                || lower.contains("place")) {
            if (ORDER_ID_PATTERN.matcher(lower).find() && !lower.contains("place") && !lower.contains("buy")) {
                return Intent.TRACK_ORDER;
            }
            return Intent.PLACE_ORDER;
        }
        if (lower.contains("under ") || lower.contains("below ") || lower.contains("less than ")
                || lower.contains("within ") || lower.contains("budget") || lower.contains("cheapest")
                || lower.contains("lowest") || lower.contains("expensive") || lower.contains("costliest")
                || lower.contains("recommend") || lower.contains("suggest") || lower.contains("best ")
                || lower.contains("for lab") || lower.contains("for exam") || lower.contains("for java")
                || lower.contains("gift") || lower.contains("sold out") || lower.contains("out of stock")) {
            return Intent.RECOMMEND;
        }
        if (lower.contains("tell me about") || lower.contains("details") || lower.contains("describe")
                || lower.contains("info about") || lower.contains("info on")) {
            return Intent.PRODUCT_INFO;
        }
        if (lower.contains("stock") || lower.contains("available") || lower.contains("price")
                || lower.contains("how much") || lower.contains("cost")) {
            return Intent.CHECK_STOCK;
        }
        if (lower.contains("search") || lower.contains("find") || lower.contains("show")
                || lower.contains("list") || lower.contains("catalog") || lower.contains("catalogue")
                || lower.contains("browse") || lower.contains("products")
                || !extractProductQuery(lower).isEmpty()) {
            return Intent.CATALOG_BROWSE;
        }
        if (ORDER_ID_PATTERN.matcher(lower).find()) {
            return Intent.TRACK_ORDER;
        }
        return Intent.UNKNOWN;
    }

    private Map<String, String> buildRecommendArgs(String lower) {
        Map<String, String> args = new LinkedHashMap<>();
        if (lower.contains("sold out") || lower.contains("out of stock")) {
            args.put("mode", "soldout");
            return args;
        }
        if (lower.contains("cheapest") || lower.contains("lowest")) {
            args.put("mode", "cheapest");
            args.put("sort", "cheapest");
        } else if (lower.contains("expensive") || lower.contains("costliest") || lower.contains("premium")) {
            args.put("mode", "filter");
            args.put("sort", "expensive");
        } else {
            args.put("mode", "filter");
        }

        Matcher maxMatcher = BUDGET_PATTERN.matcher(lower);
        if (maxMatcher.find()) {
            args.put("max_price", maxMatcher.group(1));
        }
        Matcher minMatcher = MIN_BUDGET_PATTERN.matcher(lower);
        if (minMatcher.find()) {
            args.put("min_price", minMatcher.group(1));
        }

        for (String category : CATEGORIES) {
            if (lower.contains(category.toLowerCase(Locale.ROOT))) {
                args.put("category", category);
                break;
            }
        }

        if (lower.contains("lab") || lower.contains("java") || lower.contains("study")) {
            args.put("use_case", "lab");
        } else if (lower.contains("exam")) {
            args.put("use_case", "exam");
        } else if (lower.contains("gift")) {
            args.put("use_case", "gift");
        }
        return args;
    }

    private String[] extractComparePair(String lower) {
        String stripped = lower
                .replace("compare", "")
                .replace("difference between", "")
                .replace("between", "")
                .trim();
        String[] parts = stripped.split("\\s+(?:and|vs|versus|with|to)\\s+", 2);
        if (parts.length == 2) {
            return new String[]{extractProductQuery(parts[0]), extractProductQuery(parts[1])};
        }
        return new String[]{"", ""};
    }

    private String extractPromoCode(String lower) {
        if (lower.contains("dsce10")) {
            return PromoPricing.CODE_DSCE10;
        }
        if (lower.contains("campus50")) {
            return PromoPricing.CODE_CAMPUS50;
        }
        return "";
    }

    private boolean hasPronounReference(String lower) {
        return lower.matches(".*\\b(it|that|those|this)\\b.*");
    }

    private boolean isAffirmative(String lower) {
        if (AFFIRMATIVE_WORDS.contains(lower)) {
            return true;
        }
        return lower.startsWith("yes") || lower.contains("confirm");
    }

    private boolean isNegative(String lower) {
        return NEGATIVE_WORDS.contains(lower) || lower.startsWith("no ");
    }

    private String extractOrderId(String raw, String lastOrderId) {
        Matcher matcher = ORDER_ID_PATTERN.matcher(raw);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return lastOrderId;
    }

    private int extractQuantity(String lower) {
        Matcher matcher = SMALL_QUANTITY_PATTERN.matcher(lower);
        if (matcher.find()) {
            return parseIntSafe(matcher.group(1), 1);
        }
        if (lower.contains(" two ")) return 2;
        if (lower.contains(" three ")) return 3;
        if (lower.contains(" four ")) return 4;
        if (lower.contains(" five ")) return 5;
        return 1;
    }

    private String extractProductQuery(String raw) {
        String cleaned = raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", " ")
                .trim();
        String[] tokens = cleaned.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String token : tokens) {
            if (token.isEmpty() || STOP_WORDS.contains(token)) {
                continue;
            }
            if (token.matches("\\d{1,2}")) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(token);
        }
        return sb.toString();
    }

    private int parseIntSafe(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
