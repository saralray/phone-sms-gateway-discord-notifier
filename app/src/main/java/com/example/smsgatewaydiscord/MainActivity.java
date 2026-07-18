package com.example.smsgatewaydiscord;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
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
    private EditText lineTokenInput;
    private EditText lineRecipientInput;
    private TextView permissionStatus;
    private TextView notificationStatus;
    private TextView batteryStatus;
    private TextView backgroundStatus;
    private TextView saveStatus;
    private TextView logText;
    private Button permissionButton;
    private Button notificationButton;
    private Button batteryButton;
    private Button backgroundButton;
    private Button testButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildContentView());
        refreshPermissionState();
        refreshNotificationState();
        refreshBatteryState();
        refreshBackgroundState();
        if (SettingsStore.backgroundEnabled(this)) {
            startGatewayService();
        }
        refreshLog();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshBatteryState();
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
            GatewayLog.add(this, hasSmsPermission()
                    ? "SMS permission granted"
                    : "SMS permission not granted");
            refreshLog();
        } else if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            refreshNotificationState();
            GatewayLog.add(this, hasNotificationPermission()
                    ? "Notification permission granted"
                    : "Notification permission not granted");
            refreshLog();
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
        title.setText("SMS Gateway");
        title.setTextSize(24);
        title.setGravity(Gravity.START);
        content.addView(title, matchWidthWrapHeight());

        TextView description = new TextView(this);
        description.setText("Forward received SMS messages on this phone to Discord or LINE.");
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
        saveButton.setText("Save settings");
        saveButton.setOnClickListener(v -> saveSettings());
        content.addView(saveButton, matchWidthWrapHeightWithTopMargin(12));

        TextView lineTitle = new TextView(this);
        lineTitle.setText("LINE Bot");
        lineTitle.setTextSize(18);
        content.addView(lineTitle, matchWidthWrapHeightWithTopMargin(24));

        lineTokenInput = new EditText(this);
        lineTokenInput.setHint("LINE channel access token");
        lineTokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        lineTokenInput.setSingleLine(true);
        lineTokenInput.setText(SettingsStore.getLineChannelAccessToken(this));
        content.addView(lineTokenInput, matchWidthWrapHeightWithTopMargin(8));

        lineRecipientInput = new EditText(this);
        lineRecipientInput.setHint("LINE recipient ID, for example U..., C..., or R...");
        lineRecipientInput.setInputType(InputType.TYPE_CLASS_TEXT);
        lineRecipientInput.setSingleLine(true);
        lineRecipientInput.setText(SettingsStore.getLineRecipientId(this));
        content.addView(lineRecipientInput, matchWidthWrapHeightWithTopMargin(8));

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

        batteryStatus = new TextView(this);
        batteryStatus.setTextSize(14);
        content.addView(batteryStatus, matchWidthWrapHeightWithTopMargin(20));

        batteryButton = new Button(this);
        batteryButton.setText("Allow unrestricted battery");
        batteryButton.setOnClickListener(v -> requestIgnoreBatteryOptimizations());
        content.addView(batteryButton, matchWidthWrapHeightWithTopMargin(8));

        backgroundStatus = new TextView(this);
        backgroundStatus.setTextSize(14);
        content.addView(backgroundStatus, matchWidthWrapHeightWithTopMargin(20));

        backgroundButton = new Button(this);
        backgroundButton.setOnClickListener(v -> toggleBackgroundService());
        content.addView(backgroundButton, matchWidthWrapHeightWithTopMargin(8));

        testButton = new Button(this);
        testButton.setText("Send test message");
        testButton.setOnClickListener(v -> sendTestMessage());
        content.addView(testButton, matchWidthWrapHeightWithTopMargin(20));

        saveStatus = new TextView(this);
        saveStatus.setTextSize(14);
        saveStatus.setPadding(0, dp(12), 0, 0);
        content.addView(saveStatus, matchWidthWrapHeight());

        TextView logTitle = new TextView(this);
        logTitle.setText("Log");
        logTitle.setTextSize(18);
        content.addView(logTitle, matchWidthWrapHeightWithTopMargin(24));

        LinearLayout logButtons = new LinearLayout(this);
        logButtons.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(logButtons, matchWidthWrapHeightWithTopMargin(8));

        Button refreshLogButton = new Button(this);
        refreshLogButton.setText("Refresh log");
        refreshLogButton.setOnClickListener(v -> refreshLog());
        logButtons.addView(refreshLogButton, weightedWrapHeight());

        Button clearLogButton = new Button(this);
        clearLogButton.setText("Clear log");
        clearLogButton.setOnClickListener(v -> {
            GatewayLog.clear(this);
            refreshLog();
        });
        LinearLayout.LayoutParams clearParams = weightedWrapHeight();
        clearParams.leftMargin = dp(8);
        logButtons.addView(clearLogButton, clearParams);

        logText = new TextView(this);
        logText.setTextSize(12);
        logText.setTextIsSelectable(true);
        logText.setPadding(dp(8), dp(8), dp(8), dp(8));
        content.addView(logText, matchWidthWrapHeightWithTopMargin(8));

        return scrollView;
    }

    private boolean saveSettings() {
        String webhookUrl = webhookInput.getText().toString().trim();
        if (!webhookUrl.isEmpty() && !DiscordWebhookClient.isDiscordWebhookUrl(webhookUrl)) {
            saveStatus.setText("Enter a valid Discord webhook URL.");
            return false;
        }

        String lineToken = lineTokenInput.getText().toString().trim();
        String lineRecipient = lineRecipientInput.getText().toString().trim();
        if (lineToken.isEmpty() != lineRecipient.isEmpty()) {
            saveStatus.setText("Enter both LINE token and LINE recipient ID, or leave both empty.");
            return false;
        }

        SettingsStore.setWebhookUrl(this, webhookUrl);
        SettingsStore.setLineChannelAccessToken(this, lineToken);
        SettingsStore.setLineRecipientId(this, lineRecipient);
        saveStatus.setText("Settings saved.");
        GatewayLog.add(this, "Settings saved");
        refreshLog();
        return true;
    }

    private void onIncludeBodyChanged(CompoundButton button, boolean checked) {
        SettingsStore.setIncludeMessageBody(this, checked);
        GatewayLog.add(this, checked
                ? "SMS body forwarding enabled"
                : "SMS body forwarding disabled");
        refreshLog();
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

    private void refreshBatteryState() {
        boolean ignoringOptimizations = isIgnoringBatteryOptimizations();
        batteryStatus.setText(ignoringOptimizations
                ? "Battery optimization is unrestricted for this app."
                : "Unrestricted battery mode helps the gateway survive app cleanup.");
        batteryButton.setEnabled(!ignoringOptimizations);
    }

    private boolean isIgnoringBatteryOptimizations() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        PowerManager powerManager = getSystemService(PowerManager.class);
        return powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || isIgnoringBatteryOptimizations()) {
            refreshBatteryState();
            return;
        }

        Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                .setData(Uri.parse("package:" + getPackageName()));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
        GatewayLog.add(this, "Battery optimization settings opened");
        refreshLog();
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
        GatewayServiceStarter.start(this);
        SettingsStore.setBackgroundEnabled(this, true);
        GatewayRestartScheduler.schedule(this);
        GatewayRestartScheduler.scheduleWatchdog(this);
        GatewayLog.add(this, "Background service started");
        saveStatus.setText("Background service started.");
        refreshBackgroundState();
        refreshLog();
    }

    private void stopGatewayService() {
        SettingsStore.setBackgroundEnabled(this, false);
        GatewayRestartScheduler.cancelAll(this);
        stopService(new Intent(this, GatewayForegroundService.class));
        GatewayLog.add(this, "Background service stopped");
        saveStatus.setText("Background service stopped.");
        refreshBackgroundState();
        refreshLog();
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
        if (!saveSettings()) {
            return;
        }
        testButton.setEnabled(false);
        saveStatus.setText("Sending test message...");
        executor.execute(() -> {
            boolean success = GatewaySender.sendTest(getApplicationContext());
            runOnUiThread(() -> {
                testButton.setEnabled(true);
                saveStatus.setText(success
                        ? "Test message sent."
                        : "Test message failed. Check destination settings and network connection.");
                refreshLog();
            });
        });
    }

    private void refreshLog() {
        if (logText != null) {
            logText.setText(GatewayLog.read(this));
        }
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

    private LinearLayout.LayoutParams weightedWrapHeight() {
        return new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
