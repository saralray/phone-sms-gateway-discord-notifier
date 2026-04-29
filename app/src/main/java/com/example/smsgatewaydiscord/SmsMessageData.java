package com.example.smsgatewaydiscord;

final class SmsMessageData {
    final String sender;
    final String body;
    final long timestampMillis;

    SmsMessageData(String sender, String body, long timestampMillis) {
        this.sender = sender == null || sender.isEmpty() ? "Unknown sender" : sender;
        this.body = body == null ? "" : body;
        this.timestampMillis = timestampMillis;
    }
}
