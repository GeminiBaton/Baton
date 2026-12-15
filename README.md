# Baton

Baton is a native Android chat app with a Gemini-inspired interface.

The app sends chat prompts to Google's Gemini API. Add your own Gemini API key in
**Settings**; it is encrypted with Android Keystore and stored only on the device.
API requests are billed to the Google account that owns the key.

## Build

Requirements:

- Android Studio or an Android SDK
- JDK 17
- Android API 35
- A Gemini API key

Open this repository in Android Studio and run the `app` configuration, or build from a terminal with:

```bash
./gradlew assembleDebug
```