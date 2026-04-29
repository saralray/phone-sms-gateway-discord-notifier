package com.example.smsgatewaydiscord;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class GatewayServiceStarter {
    private GatewayServiceStarter() {
    }

    static void start(Context context) {
        Intent intent = new Intent(context, GatewayForegroundService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }
}
