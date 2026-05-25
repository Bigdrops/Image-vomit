# 🤮 Image Vomit — Android App

Turn CSV, HTML, and PDF files into PNG/JPG images on Android.

---

## Features

| Mode | Input | Output |
|------|-------|--------|
| 📊 CSV Table | `.csv` file | Styled table PNG/JPG with title, theme & background |
| 🌐 HTML Render | `.html` / `.htm` | Full colour-accurate screenshot PNG/JPG |
| 📄 PDF Render | `.pdf` | Each page as high-res PNG |

### CSV Table Options
- **Title** — custom text, independently styled (Bold / Italic / Normal / Outlined)
- **Title Size** — slider from 16sp to 64sp
- **8 Table Themes** — Neon Dark, Hot Pink, Ocean Blue, Forest, Sunset, Royal Purple, Clean White, Dracula
- **12 Backgrounds** — Solid, Linear Gradient, Radial Gradient, Grid pattern, Dots pattern, Diagonal stripes

---

## Build Instructions

### Requirements
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 34 (API 34)
- Minimum device: Android 8.0 (API 26)

### Steps

1. **Clone / copy** this project folder into Android Studio:
   - File → Open → select the `ImageVomit` folder

2. **Sync Gradle**:
   - Android Studio will prompt to sync — click "Sync Now"
   - Or: File → Sync Project with Gradle Files

3. **Add JitPack** (required for PDF viewer library):
   Open `settings.gradle` and make sure it has:
   ```groovy
   repositories {
       google()
       mavenCentral()
       maven { url 'https://jitpack.io' }  // ← ADD THIS
   }
   ```

4. **Build APK**:
   - Build → Build Bundle(s) / APK(s) → Build APK(s)
   - APK will be at: `app/build/outputs/apk/debug/app-debug.apk`

5. **Install on device**:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Launcher Icons
Replace placeholder icons with real PNGs:
- `mipmap-mdpi/ic_launcher.png` → 48×48px
- `mipmap-hdpi/ic_launcher.png` → 72×72px
- `mipmap-xhdpi/ic_launcher.png` → 96×96px
- `mipmap-xxhdpi/ic_launcher.png` → 144×144px

Then update AndroidManifest.xml:
```xml
android:icon="@mipmap/ic_launcher"
android:roundIcon="@mipmap/ic_launcher_round"
```

---

## Project Structure

```
app/src/main/java/com/imagevomit/
├── ui/
│   ├── MainActivity.java          — Home screen, file picker, share intent handler
│   ├── csv/
│   │   ├── CsvTableActivity.java  — Controls: title, theme, background, export
│   │   ├── CsvParser.java         — CSV parser (handles quoted fields)
│   │   └── TableView.java         — Custom Canvas View → bitmap export
│   ├── html/
│   │   └── HtmlRenderActivity.java — WebView-based HTML renderer → screenshot
│   └── pdf/
│       └── PdfRenderActivity.java  — PdfRenderer → per-page PNG export
├── model/
│   ├── TableTheme.java             — 8 colour themes
│   └── BackgroundStyle.java        — 12 background styles
└── util/
    ├── FileUtils.java              — URI → text/bytes helpers
    └── ImageExporter.java          — Bitmap → gallery/share
```

---

## Sharing Files Into the App

You can share files directly from a file manager or other apps:
- Long press a `.csv`, `.html`, or `.pdf` file
- Tap Share
- Select **Image Vomit**
- The correct screen opens automatically

---

## Dependencies

| Library | Purpose |
|---------|---------|
| `androidx.appcompat` | Base activity support |
| `material:1.11.0` | Cards, buttons, text inputs |
| `constraintlayout` | Main screen layout |
| `android-pdf-viewer` (JitPack) | PDF display in PdfRenderActivity |
| `androidx.webkit` | Enhanced WebView support |

---

## Exporting

All exports go to `Pictures/ImageVomit/` in the device gallery.
Shared images use a `FileProvider` cache — no permission needed.

---

## License
MIT — do whatever you want with it.
