# SMS Gateway  (100% VIBE CODED)

Small Android app that forwards incoming SMS messages from the phone to Discord and/or a LINE bot.

## Features

- Runtime `RECEIVE_SMS` permission request.
- Discord webhook URL saved locally on the device.
- LINE channel access token and recipient ID saved locally on the device.
- Incoming SMS forwarding with sender, timestamp, and body.
- Optional toggle to hide SMS body content.
- Foreground background service with a persistent notification.
- Self-healing watchdog: a persistent periodic job re-checks the service about every 15 minutes and restarts it if the system killed it silently, on top of an immediate restart when the app is swiped away.
- Optional background service restart after phone reboot.
- Local in-app log with recent receive/send results.
- Discord mention parsing disabled to avoid accidental pings.
- Test button to verify the webhook before waiting for a real SMS.

## Build and run

1. Open this directory in Android Studio.
2. Let Android Studio sync the Gradle project.
3. Build and install the `app` module on an Android phone with a SIM/eSIM that can receive SMS.
4. Configure at least one destination:
   - Discord: create a webhook in the target channel and paste the webhook URL.
   - LINE: paste your Messaging API channel access token and recipient ID.
5. Open the app, save settings, and allow SMS receiving permission.
6. Allow notifications if prompted.
7. Press **Allow unrestricted battery** and approve the Android battery optimization prompt.
8. Press **Start background service**.
9. Press **Send test message** to confirm the destination works.
10. Check the in-app log if a send fails.

After a phone reboot, the app will request restarting the background service automatically if it was enabled before reboot. While background mode is enabled, a persistent periodic watchdog keeps re-checking that the service is alive and restarts it if Android or a vendor battery manager killed it, so it keeps running without reopening the app. Some Android vendors still require allowing autostart or disabling battery optimization for reliable background operation.

The project uses:

- Java
- Android Gradle Plugin `8.7.3`
- `compileSdk` / `targetSdk` `35`
- No third-party runtime dependencies

## LINE setup

Use the LINE Developers console to create or configure a Messaging API channel. The app needs:

- A channel access token.
- A recipient ID:
  - User ID starts with `U`.
  - Group ID starts with `C`.
  - Room ID starts with `R`.

For a LINE push message to be delivered, the user must have added your LINE Official Account as a friend, or the bot must be in the target group/room.

## Notes

- The Discord webhook URL and LINE channel access token are secrets.
- Keep the persistent notification active for the most reliable background operation.
- Some Android vendors restrict background work aggressively. Use the in-app **Allow unrestricted battery** button, and enable any vendor-specific Autostart/Run in background setting for this app.
- Android does not allow an app to keep receiving broadcasts after the user force-stops it from system settings or after an OEM tool force-stops the package. Open the app again after a force stop.
- This app forwards only messages received while it is installed and has SMS permission.
