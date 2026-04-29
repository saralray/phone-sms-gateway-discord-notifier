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

final class LineBotClient {
    private static final String TAG = "LineBotClient";
    private static final String PUSH_URL = "https://api.line.me/v2/bot/message/push";
    private static final int CONNECT_TIMEOUT_MS = 8_000;
    private static final int READ_TIMEOUT_MS = 8_000;
    private static final int LINE_TEXT_LIMIT = 5000;

    private LineBotClient() {
    }

    static boolean hasConfig(Context context) {
        return !SettingsStore.getLineChannelAccessToken(context).isEmpty()
                && !SettingsStore.getLineRecipientId(context).isEmpty();
    }

    static boolean postSms(Context context, SmsMessageData sms) {
        String token = SettingsStore.getLineChannelAccessToken(context);
        String recipientId = SettingsStore.getLineRecipientId(context);
        if (token.isEmpty() || recipientId.isEmpty()) {
            Log.w(TAG, "LINE channel access token or recipient ID is missing");
            return false;
        }

        try {
            return postJson(token, buildPayload(context, recipientId, sms));
        } catch (JSONException | IOException e) {
            Log.e(TAG, "Failed to post SMS to LINE", e);
            return false;
        }
    }

    private static JSONObject buildPayload(
            Context context,
            String recipientId,
            SmsMessageData sms
    ) throws JSONException {
        JSONObject message = new JSONObject();
        message.put("type", "text");
        message.put("text", GatewayMessageFormatter.truncate(
                GatewayMessageFormatter.formatSms(context, sms),
                LINE_TEXT_LIMIT
        ));

        JSONArray messages = new JSONArray();
        messages.put(message);

        JSONObject payload = new JSONObject();
        payload.put("to", recipientId);
        payload.put("messages", messages);
        payload.put("notificationDisabled", false);
        return payload;
    }

    private static boolean postJson(String token, JSONObject payload) throws IOException {
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        HttpURLConnection connection = (HttpURLConnection) new URL(PUSH_URL).openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("User-Agent", "AndroidSmsGateway/1.0");
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(body);
            }

            int status = connection.getResponseCode();
            if (status >= 200 && status < 300) {
                return true;
            }

            Log.w(TAG, "LINE returned HTTP " + status + ": " + readResponse(connection));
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
