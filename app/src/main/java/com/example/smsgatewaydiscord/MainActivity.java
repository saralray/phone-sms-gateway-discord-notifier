package com.example.smsgatewaydiscord;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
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

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText webhookInput;
    private TextView permissionStatus;
    private TextView saveStatus;
    private Button permissionButton;
    private Button testButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildContentView());
        refreshPermissionState();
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
