package com.elmaktabatech.androidbeta;

import org.json.JSONObject;

final class StoreCategory {
    final int id;
    final String name;
    final String slug;
    final int count;
    final String imageUrl;

    StoreCategory(JSONObject json) {
        id = json.optInt("id", 0);
        name = json.optString("name", "قسم");
        slug = json.optString("slug", "");
        count = json.optInt("count", 0);
        JSONObject image = json.optJSONObject("image");
        imageUrl = image == null ? "" : image.optString("src", "");
    }
}
