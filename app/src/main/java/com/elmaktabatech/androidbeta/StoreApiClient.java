package com.elmaktabatech.androidbeta;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

final class StoreApiClient {
    private static final String API = "https://elmaktabatech.com/wp-json/wc/store/v1";

    private StoreApiClient() {}

    static JSONArray getCategories() throws IOException, JSONException {
        return getArray("/products/categories?per_page=80&hide_empty=true");
    }

    static JSONArray getProducts(int perPage, int page) throws IOException, JSONException {
        return getArray("/products?per_page=" + perPage + "&page=" + page + "&orderby=popularity&order=desc");
    }

    static JSONArray getProductsForCategory(int categoryId, int perPage, int page)
            throws IOException, JSONException {
        return getArray("/products?category=" + categoryId + "&per_page=" + perPage
                + "&page=" + page + "&orderby=popularity&order=desc");
    }

    static JSONArray searchProducts(String query, int perPage) throws IOException, JSONException {
        return getArray("/products?search=" + URLEncoder.encode(query, "UTF-8")
                + "&per_page=" + perPage + "&catalog_visibility=search");
    }

    static JSONObject getProduct(int productId) throws IOException, JSONException {
        return getObject("/products/" + productId);
    }

    static JSONArray getProductVariations(int productId, int perPage)
            throws IOException, JSONException {
        return getArray("/products?type=variation&parent=" + productId + "&per_page=" + perPage);
    }

    static JSONArray getProductReviews(int productId, int perPage, int page)
            throws IOException, JSONException {
        return getArray("/products/reviews?product_id=" + productId
                + "&per_page=" + perPage + "&page=" + page + "&orderby=date&order=desc");
    }

    static JSONArray getProductAttributes() throws IOException, JSONException {
        return getArray("/products/attributes");
    }

    static JSONArray getProductAttributeTerms(int attributeId, int perPage)
            throws IOException, JSONException {
        return getArray("/products/attributes/" + attributeId + "/terms?per_page=" + perPage);
    }

    private static JSONArray getArray(String path) throws IOException, JSONException {
        Object parsed = new org.json.JSONTokener(request(path)).nextValue();
        if (!(parsed instanceof JSONArray)) {
            throw new JSONException("The store API returned a non-list response.");
        }
        return (JSONArray) parsed;
    }

    private static JSONObject getObject(String path) throws IOException, JSONException {
        Object parsed = new org.json.JSONTokener(request(path)).nextValue();
        if (!(parsed instanceof JSONObject)) {
            throw new JSONException("The store API returned an unexpected response.");
        }
        return (JSONObject) parsed;
    }

    private static String request(String path) throws IOException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(API + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(18000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "ElmaktabaTechAndroid/0.6.0");

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String body = readAll(stream);
            if (status < 200 || status >= 300) {
                String shortBody = body.length() > 240 ? body.substring(0, 240) : body;
                throw new IOException("Store API HTTP " + status + ": " + shortBody);
            }
            return body;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }
}
