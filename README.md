# SMS Discord Gateway

Small Android app that forwards incoming SMS messages from the phone to a Discord webhook.

## Features

- Runtime `RECEIVE_SMS` permission request.
- Discord webhook URL saved locally on the device.
- Incoming SMS forwarding with sender, timestamp, and body.
- Optional toggle to hide SMS body content.
- Foreground background service with a persistent notification.
- Discord mention parsing disabled to avoid accidental pings.
- Test button to verify the webhook before waiting for a real SMS.

## Build and run

1. Open this directory in Android Studio.
2. Let Android Studio sync the Gradle project.
3. Build and install the `app` module on an Android phone with a SIM/eSIM that can receive SMS.
4. Create a Discord webhook in the target channel.
5. Open the app, paste the webhook URL, save it, and allow SMS receiving permission.
6. Allow notifications if prompted.
7. Press **Start background service**.
8. Press **Send test to Discord** to confirm the webhook works.

The project uses:

- Java
- Android Gradle Plugin `8.7.3`
- `compileSdk` / `targetSdk` `35`
- No third-party runtime dependencies

## Notes

- The webhook URL is a secret. Anyone with it can post to that Discord channel.
- Keep the persistent notification active for the most reliable background operation.
- Some Android vendors restrict background work aggressively. If messages stop forwarding, disable battery optimization for this app.
- This app forwards only messages received while it is installed and has SMS permission.
