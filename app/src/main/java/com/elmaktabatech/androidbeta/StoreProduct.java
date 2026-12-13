package com.elmaktabatech.androidbeta;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

final class StoreProduct {
    final int id;
    final String name;
    final String permalink;
    final String imageUrl;
    final List<String> imageUrls;
    final String sku;
    final String price;
    final String regularPrice;
    final String shortDescription;
    final String description;
    final String averageRating;
    final int reviewCount;
    final boolean onSale;
    final boolean inStock;
    final boolean hasOptions;
    final boolean isPurchasable;
    final String lowStockRemaining;
    final JSONObject raw;

    StoreProduct(JSONObject json) {
        raw = json;
        id = json.optInt("id", 0);
        name = json.optString("name", "منتج");
        permalink = json.optString("permalink", "https://elmaktabatech.com/");
        sku = json.optString("sku", "");
        shortDescription = json.optString("short_description", "");
        description = json.optString("description", "");
        onSale = json.optBoolean("on_sale", false);
        inStock = json.optBoolean("is_in_stock", false);
        hasOptions = json.optBoolean("has_options", false);
        isPurchasable = json.optBoolean("is_purchasable", true);
        averageRating = json.optString("average_rating", "");
        reviewCount = json.optInt("review_count", 0);
        lowStockRemaining = json.isNull("low_stock_remaining")
                ? "" : json.optString("low_stock_remaining", "");

        imageUrls = new ArrayList<>();
        JSONArray images = json.optJSONArray("images");
        if (images != null) {
            for (int i = 0; i < images.length(); i++) {
                JSONObject image = images.optJSONObject(i);
                if (image == null) continue;
                String src = image.optString("src", "");
                if (!src.isEmpty() && !imageUrls.contains(src)) imageUrls.add(src);
            }
        }
        imageUrl = imageUrls.isEmpty() ? "" : imageUrls.get(0);

        JSONObject prices = json.optJSONObject("prices");
        price = formatPrice(prices, "price");
        regularPrice = formatPrice(prices, "regular_price");
    }

    private static String formatPrice(JSONObject prices, String key) {
        if (prices == null) return "السعر غير متاح";
        String raw = prices.optString(key, "");
        if (raw.isEmpty()) return "السعر غير متاح";
        int minorUnit = prices.optInt("currency_minor_unit", 2);
        String symbol = prices.optString("currency_symbol", "");
        try {
            BigDecimal value = new BigDecimal(raw).movePointLeft(minorUnit)
                    .setScale(minorUnit, RoundingMode.HALF_UP);
            String number = value.stripTrailingZeros().toPlainString();
            if (number.indexOf('.') >= 0) {
                String[] parts = number.split("\\.");
                String fraction = parts.length > 1 ? parts[1] : "";
                if (fraction.length() == 1) number += "0";
            }
            if (symbol.isEmpty()) {
                String code = prices.optString("currency_code", "EGP");
                symbol = "EGP".equalsIgnoreCase(code) ? "ج.م" : code;
            }
            return number + " " + symbol;
        } catch (Exception e) {
            return raw;
        }
    }
}
