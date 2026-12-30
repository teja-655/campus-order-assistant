package com.dsce.aiml.orderassistant.tool;

import java.util.Locale;

/**
 * Shared student promo-code pricing helper used across tools and cart checkout.
 */
public final class PromoPricing {
    public static final String CODE_DSCE10 = "DSCE10";
    public static final String CODE_CAMPUS50 = "CAMPUS50";

    private PromoPricing() {
    }

    public static String normalizeCode(String rawCode) {
        return rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
    }

    public static double computeDiscount(double subtotal, String rawCode) {
        String code = normalizeCode(rawCode);
        if (CODE_DSCE10.equals(code)) {
            return Math.round(subtotal * 0.10);
        }
        if (CODE_CAMPUS50.equals(code) && subtotal >= 500.0) {
            return 50.0;
        }
        return 0.0;
    }

    public static boolean isValidCode(String rawCode) {
        String code = normalizeCode(rawCode);
        return CODE_DSCE10.equals(code) || CODE_CAMPUS50.equals(code);
    }

    public static String describePromoRule(String rawCode, double subtotal) {
        String code = normalizeCode(rawCode);
        if (CODE_DSCE10.equals(code)) {
            return "DSCE10 applied (10% student discount)";
        }
        if (CODE_CAMPUS50.equals(code)) {
            if (subtotal >= 500.0) {
                return "CAMPUS50 applied (Rs. 50 off orders >= Rs. 500)";
            }
            return "CAMPUS50 requires a minimum subtotal of Rs. 500";
        }
        return code.isEmpty() ? "" : "Unknown promo code '" + code + "' (valid: DSCE10, CAMPUS50)";
    }
}
