# Skeleton

A tiny Android meme app that opens directly into a looping video and can install the same clip as a live wallpaper.

## Video asset

Place the supplied video at `app/src/main/assets/dancing.mp4` before building. The asset is intentionally kept separate from the source scaffold so the original clip can be added without changing the app code.

## Build

Open the project in Android Studio or run `gradle assembleDebug` with Android SDK 35 installed. GitHub Actions builds a debug APK on every push to `main`.

## Features

- Full-screen video playback immediately on launch, looping with audio.
- Native Android `WallpaperService` live wallpaper, looping silently.
- Button opens Android's live-wallpaper preview and apply flow.
- No network permissions or analytics.

Minimum Android: API 23.
