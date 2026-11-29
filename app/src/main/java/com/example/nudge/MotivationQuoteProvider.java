package com.example.nudge;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class MotivationQuoteProvider {
    private static final String TAG = "MotivationQuote";
    private static final String API_URL = "https://zenquotes.io/api/random";
    private static final String[] FALLBACK_QUOTES = {
            "Small steps every day lead to big changes.",
            "Focus on the next step, not the whole staircase.",
            "Progress is built by showing up again.",
            "You do not have to be perfect; you just have to begin."
    };

    private MotivationQuoteProvider() {
    }

    static String getDailyQuote() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(API_URL).openConnection();
            connection.setConnectTimeout(2500);
            connection.setReadTimeout(2500);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");

            try (InputStream stream = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                JSONArray quotes = new JSONArray(response.toString());
                String quote = quotes.getJSONObject(0).optString("q", "").trim();
                String author = quotes.getJSONObject(0).optString("a", "").trim();
                if (!quote.isEmpty()) {
                    return author.isEmpty()
                            ? quote + "\n— ZenQuotes.io"
                            : quote + "\n— " + author + " · ZenQuotes.io";
                }
                Log.w(TAG, "Quote service returned an empty quote; using offline fallback.");
            }
        } catch (IOException | JSONException exception) {
            Log.w(TAG, "Could not fetch an online quote; using offline fallback.", exception);
        } finally {
            if (connection != null) connection.disconnect();
        }

        int index = (int) (System.currentTimeMillis() % FALLBACK_QUOTES.length);
        return FALLBACK_QUOTES[index] + "\n— Stay on Target";
    }
}
