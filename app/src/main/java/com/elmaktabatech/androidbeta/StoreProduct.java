package com.elmaktabatech.androidbeta;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class StoreProduct {
    final int id;
    final String name;
    final String permalink;
    final String imageUrl;
    final String price;
    final String regularPrice;
    final String shortDescription;
    final String description;
    final boolean onSale;
    final boolean inStock;
    final boolean hasOptions;
    final JSONObject raw;

    StoreProduct(JSONObject json) {
        raw = json;
        id = json.optInt("id", 0);
        name = json.optString("name", "منتج");
        permalink = json.optString("permalink", "https://elmaktabatech.com/");
        shortDescription = json.optString("short_description", "");
        description = json.optString("description", "");
        onSale = json.optBoolean("on_sale", false);
        inStock = json.optBoolean("is_in_stock", false);
        hasOptions = json.optBoolean("has_options", false);

        JSONArray images = json.optJSONArray("images");
        JSONObject firstImage = images == null || images.length() == 0
                ? null : images.optJSONObject(0);
        imageUrl = firstImage == null ? "" : firstImage.optString("src", "");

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
