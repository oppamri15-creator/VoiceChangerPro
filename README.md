# Voice Changer Pro — Android starter MVP

## Included in this starter
- Arabic interface.
- Microphone permission request.
- Live microphone monitoring inside this app.
- Deep / normal / high presets and pitch-rate slider.

## Important limitation
This first version processes and plays microphone audio inside the app. Ordinary Android apps cannot globally replace the microphone signal used by other apps, TikTok Live, or cellular calls. Compatibility with external calls and live streaming cannot be guaranteed on a standard Android phone.

## Build an APK without a computer (cloud build)
1. On your phone, create a GitHub account or sign in at https://github.com.
2. Create a new **public** repository named `VoiceChangerPro` (public is needed for the free GitHub Actions workflow on a free account).
3. Extract this ZIP on your phone, then upload the *contents* of the `VoiceChangerPro` folder to the repository. Make sure the `.github/workflows/android-apk.yml` file is included.
4. Open the repository's **Actions** tab. If asked, enable workflows.
5. Open **Build Android APK** and tap **Run workflow**.
6. When it finishes successfully, open the run, scroll to **Artifacts**, and download `VoiceChangerPro-debug-apk`.
7. Extract the downloaded artifact ZIP and tap `app-debug.apk` to install. Android may ask you to allow installs from that browser or file manager. Only install APKs you built from this repository.

The workflow builds a debug APK for testing. It is not a Play Store release.
