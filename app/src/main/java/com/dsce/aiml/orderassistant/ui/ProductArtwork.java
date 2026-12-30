package com.dsce.aiml.orderassistant.ui;

import androidx.annotation.DrawableRes;

import com.dsce.aiml.orderassistant.R;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Maps catalog product IDs to bundled studio product artwork drawables.
 */
public final class ProductArtwork {
    private static final Map<String, Integer> ARTWORK_BY_ID;

    static {
        Map<String, Integer> map = new HashMap<>();
        map.put("P101", R.drawable.prod_p101_notebook);
        map.put("P102", R.drawable.prod_p102_hoodie);
        map.put("P103", R.drawable.prod_p103_mouse);
        map.put("P104", R.drawable.prod_p104_usbc_hub);
        map.put("P105", R.drawable.prod_p105_lab_manual);
        map.put("P106", R.drawable.prod_p106_keyboard);
        map.put("P107", R.drawable.prod_p107_bottle);
        map.put("P108", R.drawable.prod_p108_calculator);
        map.put("P109", R.drawable.prod_p109_tote);
        map.put("P110", R.drawable.prod_p110_pens);
        map.put("P111", R.drawable.prod_p111_stand);
        map.put("P112", R.drawable.prod_p112_dsa_book);
        map.put("P113", R.drawable.prod_p113_cap);
        map.put("P114", R.drawable.prod_p114_powerbank);
        map.put("P115", R.drawable.prod_p115_graphpad);
        ARTWORK_BY_ID = Collections.unmodifiableMap(map);
    }

    private ProductArtwork() {
    }

    @DrawableRes
    public static int resolveDrawable(String productId) {
        if (productId != null) {
            Integer resId = ARTWORK_BY_ID.get(productId.trim().toUpperCase(Locale.ROOT));
            if (resId != null) {
                return resId;
            }
        }
        return R.drawable.prod_p101_notebook;
    }
}
