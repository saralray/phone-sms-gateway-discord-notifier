package com.example.smsgatewaydiscord;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class DiscordWebhookClient {
    private static final String TAG = "DiscordWebhookClient";
    private static final int CONNECT_TIMEOUT_MS = 8_000;
    private static final int READ_TIMEOUT_MS = 8_000;
    private static final int DISCORD_CONTENT_LIMIT = 2000;

    private DiscordWebhookClient() {
    }

    static boolean postSms(Context context, SmsMessageData sms) {
        return postText(context, GatewayMessageFormatter.formatSms(context, sms));
    }

    static boolean postText(Context context, String text) {
        String webhookUrl = SettingsStore.getWebhookUrl(context);
        if (!isDiscordWebhookUrl(webhookUrl)) {
            Log.w(TAG, "Discord webhook URL is missing or invalid");
            return false;
        }

        try {
            return postJson(webhookUrl, buildPayload(text));
        } catch (JSONException | IOException e) {
            Log.e(TAG, "Failed to post message to Discord", e);
            return false;
        }
    }

    static boolean sendTest(Context context) {
        SmsMessageData testMessage = new SmsMessageData(
                "SMS Gateway",
                "Test message from Android SMS Discord Gateway.",
                System.currentTimeMillis()
        );
        return postSms(context, testMessage);
    }

    static boolean isDiscordWebhookUrl(String url) {
        if (url == null) {
            return false;
        }
        String trimmed = url.trim();
        return trimmed.startsWith("https://discord.com/api/webhooks/")
                || trimmed.startsWith("https://discordapp.com/api/webhooks/");
    }

    private static JSONObject buildPayload(String text) throws JSONException {
        JSONObject payload = new JSONObject();
        payload.put("username", "Android SMS Gateway");
        payload.put("content", GatewayMessageFormatter.truncate(text, DISCORD_CONTENT_LIMIT));

        JSONObject allowedMentions = new JSONObject();
        allowedMentions.put("parse", new JSONArray());
        payload.put("allowed_mentions", allowedMentions);
        return payload;
    }

    private static boolean postJson(String webhookUrl, JSONObject payload) throws IOException {
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        HttpURLConnection connection = (HttpURLConnection) new URL(webhookUrl).openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("User-Agent", "AndroidSmsGatewayDiscord/1.0");
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(body);
            }

            int status = connection.getResponseCode();
            if (status >= 200 && status < 300) {
                return true;
            }

            Log.w(TAG, "Discord returned HTTP " + status + ": " + readResponse(connection));
            return false;
        } finally {
            connection.disconnect();
        }
    }

    private static String readResponse(HttpURLConnection connection) {
        InputStream stream;
        try {
            stream = connection.getErrorStream();
            if (stream == null) {
                stream = connection.getInputStream();
            }
        } catch (IOException e) {
            return "";
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        } catch (IOException e) {
            return "";
        }
    }

}
