package com.example.smsgatewaydiscord;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int REQUEST_RECEIVE_SMS = 1001;
    private static final int REQUEST_POST_NOTIFICATIONS = 1002;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText webhookInput;
    private TextView permissionStatus;
    private TextView notificationStatus;
    private TextView backgroundStatus;
    private TextView saveStatus;
    private Button permissionButton;
    private Button notificationButton;
    private Button backgroundButton;
    private Button testButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildContentView());
        refreshPermissionState();
        refreshNotificationState();
        refreshBackgroundState();
        if (SettingsStore.backgroundEnabled(this)) {
            startGatewayService();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECEIVE_SMS) {
            refreshPermissionState();
        } else if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            refreshNotificationState();
        }
    }

    private View buildContentView() {
        int padding = dp(20);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);
        scrollView.addView(content);

        TextView title = new TextView(this);
        title.setText("SMS Discord Gateway");
        title.setTextSize(24);
        title.setGravity(Gravity.START);
        content.addView(title, matchWidthWrapHeight());

        TextView description = new TextView(this);
        description.setText("Forward received SMS messages on this phone to a Discord webhook.");
        description.setTextSize(15);
        description.setPadding(0, dp(8), 0, dp(16));
        content.addView(description, matchWidthWrapHeight());

        webhookInput = new EditText(this);
        webhookInput.setHint("Discord webhook URL");
        webhookInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        webhookInput.setSingleLine(true);
        webhookInput.setText(SettingsStore.getWebhookUrl(this));
        content.addView(webhookInput, matchWidthWrapHeight());

        Button saveButton = new Button(this);
        saveButton.setText("Save webhook");
        saveButton.setOnClickListener(v -> saveWebhook());
        content.addView(saveButton, matchWidthWrapHeightWithTopMargin(12));

        Switch includeBodySwitch = new Switch(this);
        includeBodySwitch.setText("Include SMS message body");
        includeBodySwitch.setChecked(SettingsStore.includeMessageBody(this));
        includeBodySwitch.setOnCheckedChangeListener(this::onIncludeBodyChanged);
        content.addView(includeBodySwitch, matchWidthWrapHeightWithTopMargin(12));

        permissionStatus = new TextView(this);
        permissionStatus.setTextSize(14);
        content.addView(permissionStatus, matchWidthWrapHeightWithTopMargin(20));

        permissionButton = new Button(this);
        permissionButton.setText("Allow SMS receiving");
        permissionButton.setOnClickListener(v -> requestSmsPermission());
        content.addView(permissionButton, matchWidthWrapHeightWithTopMargin(8));

        notificationStatus = new TextView(this);
        notificationStatus.setTextSize(14);
        content.addView(notificationStatus, matchWidthWrapHeightWithTopMargin(20));

        notificationButton = new Button(this);
        notificationButton.setText("Allow notifications");
        notificationButton.setOnClickListener(v -> requestNotificationPermission());
        content.addView(notificationButton, matchWidthWrapHeightWithTopMargin(8));

        backgroundStatus = new TextView(this);
        backgroundStatus.setTextSize(14);
        content.addView(backgroundStatus, matchWidthWrapHeightWithTopMargin(20));

        backgroundButton = new Button(this);
        backgroundButton.setOnClickListener(v -> toggleBackgroundService());
        content.addView(backgroundButton, matchWidthWrapHeightWithTopMargin(8));

        testButton = new Button(this);
        testButton.setText("Send test to Discord");
        testButton.setOnClickListener(v -> sendTestMessage());
        content.addView(testButton, matchWidthWrapHeightWithTopMargin(20));

        saveStatus = new TextView(this);
        saveStatus.setTextSize(14);
        saveStatus.setPadding(0, dp(12), 0, 0);
        content.addView(saveStatus, matchWidthWrapHeight());

        return scrollView;
    }

    private boolean saveWebhook() {
        String webhookUrl = webhookInput.getText().toString().trim();
        if (!webhookUrl.isEmpty() && !DiscordWebhookClient.isDiscordWebhookUrl(webhookUrl)) {
            saveStatus.setText("Enter a valid Discord webhook URL.");
            return false;
        }

        SettingsStore.setWebhookUrl(this, webhookUrl);
        saveStatus.setText(webhookUrl.isEmpty() ? "Webhook cleared." : "Webhook saved.");
        return true;
    }

    private void onIncludeBodyChanged(CompoundButton button, boolean checked) {
        SettingsStore.setIncludeMessageBody(this, checked);
    }

    private void requestSmsPermission() {
        if (hasSmsPermission()) {
            refreshPermissionState();
            return;
        }
        requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, REQUEST_RECEIVE_SMS);
    }

    private void refreshPermissionState() {
        boolean hasPermission = hasSmsPermission();
        permissionStatus.setText(hasPermission
                ? "SMS receiving permission is enabled."
                : "SMS receiving permission is required before messages can be forwarded.");
        permissionButton.setEnabled(!hasPermission);
    }

    private boolean hasSmsPermission() {
        return checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotificationPermission()) {
            refreshNotificationState();
            return;
        }
        requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQUEST_POST_NOTIFICATIONS
        );
    }

    private void refreshNotificationState() {
        boolean required = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
        boolean hasPermission = hasNotificationPermission();
        notificationStatus.setText(!required || hasPermission
                ? "Notification permission is enabled."
                : "Notification permission is needed for the background service notification.");
        notificationButton.setEnabled(required && !hasPermission);
    }

    private boolean hasNotificationPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void toggleBackgroundService() {
        if (SettingsStore.backgroundEnabled(this)) {
            stopGatewayService();
        } else {
            if (!hasNotificationPermission()) {
                requestNotificationPermission();
                saveStatus.setText("Allow notifications, then start background mode again.");
                return;
            }
            startGatewayService();
        }
    }

    private void startGatewayService() {
        Intent intent = new Intent(this, GatewayForegroundService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        SettingsStore.setBackgroundEnabled(this, true);
        refreshBackgroundState();
    }

    private void stopGatewayService() {
        stopService(new Intent(this, GatewayForegroundService.class));
        SettingsStore.setBackgroundEnabled(this, false);
        refreshBackgroundState();
    }

    private void refreshBackgroundState() {
        boolean enabled = SettingsStore.backgroundEnabled(this);
        backgroundStatus.setText(enabled
                ? "Background service is running."
                : "Background service is stopped.");
        backgroundButton.setText(enabled
                ? "Stop background service"
                : "Start background service");
    }

    private void sendTestMessage() {
        if (!saveWebhook()) {
            return;
        }
        testButton.setEnabled(false);
        saveStatus.setText("Sending test message...");
        executor.execute(() -> {
            boolean success = DiscordWebhookClient.sendTest(getApplicationContext());
            runOnUiThread(() -> {
                testButton.setEnabled(true);
                saveStatus.setText(success
                        ? "Test message sent."
                        : "Test message failed. Check the webhook URL and network connection.");
            });
        });
    }

    private LinearLayout.LayoutParams matchWidthWrapHeight() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private LinearLayout.LayoutParams matchWidthWrapHeightWithTopMargin(int marginDp) {
        LinearLayout.LayoutParams params = matchWidthWrapHeight();
        params.topMargin = dp(marginDp);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
