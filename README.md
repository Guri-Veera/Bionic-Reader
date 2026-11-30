# Bionic Reader

An Android app that makes long text easier to read by **bolding the first part of every word** ("bionic reading"), giving your eyes an anchor so your brain can fill in the rest. Browse websites with live bionic formatting, open PDFs or scanned images with in-place bionic overlays, share pages from Chrome, or paste text straight into a calm, distraction-free reader.

Built with Kotlin, Jetpack Compose, Hilt, Room, and a warm **"Organic" design system** (cream background, terracotta and sage accents, rounded cards). 100% free and offline-first.

## Features

- **Multiple ways to read:**
  - **In-App Bionic Web Browser:** Browse websites normally with live DOM bionic injection (`Bionic ON/OFF` pill), automatic SPA/scroll updates, scroll progress tracking, and one-tap **Reader View** extraction
  - **PDF Reader:** Open PDFs from your device or via Share/View intents; generates and previews a bionified PDF in internal storage with a live 60fps `Canvas` overlay, `PDF` | `Text` toggle, and optional **Download** to device
  - **Image / Screenshot OCR:** Scan photos or screenshots offline via ML Kit Text Recognition, previewing the original image with live bionic word-box overlays, `Image` | `Text` toggle, and optional PNG **Download**
  - **Paste or Share:** Paste a link or plain text on the Home screen, share pages/PDFs/images from any app, or select text in any app and choose *Bionic Reader*
  - **Floating Quick-Read Bubble (optional):** Draggable system overlay bubble for quick access to clipboard reading, the Bionic Browser, and on-screen text capture
- **Enhanced Reader & ADHD Focus Aids:**
  - Bionic on/off switch, anchor strength slider (`25%–75%`), and bold style options (*Bold Weight*, *Warm Tint*, *Subtle Underline*)
  - 4 calm reading themes (*Warm Cream*, *Soft Sepia*, *Sage Mist*, *Calm Dark*), text size, and line spacing controls
  - **Paragraph Focus** mode (tap a paragraph to spotlight it and dim the rest), **Auto-Scroll**, and **Read Aloud (TTS)** with paragraph highlighting and speed control
- **Library & History:**
  - 1-tap **Pick up where you left off** card on Home with automatic reading progress saving
  - Deduplicated **Documents** library with full-text search, bookmarking, and source filters (`WEB`, `PDF`, `OCR`, `PASTE`)
  - Separate chronological **Activity Log** tracking reading sessions
- **Interactive Onboarding:** 3-step setup with a live bionic strength preview and theme/size picker

## Requirements

- A recent stable **Android Studio** that supports Android Gradle Plugin 9.3.3 (if Studio shows an update prompt on open, accept it)
- **Android SDK Platform 37** (install via *Tools > SDK Manager > SDK Platforms*)
- Internet access on first sync, to download Gradle, dependencies, and the JDK the project requests
- A device or emulator running **Android 7.0 (API 24) or higher**

## Setup from GitHub

1. **Clone the repo.** In Android Studio: *File > New > Project from Version Control*, paste the URL, and choose a local folder:
   ```
   https://github.com/Guri-Veera/Bionic-Reader.git
   ```
   Or clone with git and open the folder:
   ```
   git clone https://github.com/Guri-Veera/Bionic-Reader.git
   ```
   then *File > Open* and select the `BionicReader` folder (the one containing `settings.gradle.kts`).
2. **Let Gradle sync.** Wait for the progress bar at the bottom to finish. The first sync can take several minutes. Android Studio creates `local.properties` with your SDK path automatically; it is not stored in the repo.
3. If Studio reports a missing SDK platform, click the link in the error (or open the SDK Manager) and install **Android SDK Platform 37**, then sync again.

## Run the app

**On an emulator**
1. Open *Tools > Device Manager* and click **Create Virtual Device**.
2. Pick a phone (for example *Pixel 7*) and a system image (API 34 or 35 with Google APIs is a stable choice), then finish.
3. Select the device in the toolbar dropdown and press the green **Run** button.

**On a physical phone**
1. Enable *Developer options* and *USB debugging* on the phone.
2. Plug it in, accept the debugging prompt, select it in the toolbar dropdown, and press **Run**.

## How to use the app

1. **Onboarding:** On first launch, slide the anchor strength preview, pick your preferred reading theme and text size, and tap **Start reading**.
2. **Quick demo:** Tap **Sample** on the Home screen, then tap the tune (`⚙`) icon to try *Bionic Anchors*, *Bold Style*, *Paragraph Focus*, *Auto-Scroll*, or the speaker icon for *Read Aloud (TTS)*.
3. **Browse the web:** Open the **Browser** tab (or tap **Open Bionic Web Browser**). Pages are bionified automatically as you browse, and you can tap **Reader View** anytime for distraction-free reading.
4. **Open a PDF or Image:** Tap **Open PDF** or **Scan Image** on Home (or share one from another app). Use the **PDF** / **Image** | **Text** pill to switch views, or tap the **Download** icon to save a bionified copy to your device.
5. **Share or select text:** Share a link, PDF, or image from Chrome or any app to **Bionic Reader**, or select text and choose **Bionic Reader** from the selection menu.
6. **Floating Bubble (optional):** Enable **Floating Quick-Read Bubble** in **Settings** and grant *Display over other apps* when prompted.

## Project structure

```
BionicReader/
├── app/                          App shell, Hilt DI, Navigation, MainActivity intent handling
├── core/
│   ├── bionic/                   BionicCore algorithm (pure Kotlin, configurable intensity & saccades)
│   ├── content/                  ArticleExtractor (OkHttp + Readability4J + Jsoup)
│   ├── model/                    Shared domain models (Article, ReadingSettings, SourceType, etc.)
│   ├── ocr/                      OcrExtractor (ML Kit text recognition + word-box image overlay)
│   ├── pdf/                      PdfExtractor (pdfbox-android + PdfRenderer bionic PDF generation)
│   └── tts/                      TtsManager (Android TextToSpeech wrapper with progress tracking)
├── data/                         Room database (BionicDatabase, DAOs), SettingsDataStore, Repositories
├── ui/
│   ├── theme/                    Organic design system (Color, Type, Dimens, Theme)
│   └── components/               Reusable Organic Compose components
├── feature/
│   ├── onboarding/               3-step interactive onboarding flow
│   ├── library/                  HomeScreen (1-tap resume, quick actions) + LibraryScreen (Documents & Activity Log)
│   ├── browser/                  In-app WebView browser with live DOM bionic JS injection
│   ├── reader/                   ReaderScreen (text reader, live PDF preview, live OCR image preview, TTS)
│   ├── settings/                 SettingsScreen (reading defaults, live permission refresh)
│   └── overlay/                  FloatingBubbleService + BionicAccessibilityService
├── gradle/                       Version catalog (libs.versions.toml) and Gradle wrapper
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

### How it works

- `BionicCore.segments(text, intensity, saccadeInterval)` splits text into word and non-word pieces and marks the leading fraction of each word as bold.
- `ArticleExtractor` fetches URLs with OkHttp and extracts clean article content via Readability4J with a Jsoup fallback.
- `BrowserScreen` injects an idempotent JavaScript `TreeWalker` + debounced `MutationObserver` into `WebView` (wrapping words in `<span class="bionic-wrap">` to avoid flex/grid spacing issues) and tracks scroll progress.
- `PdfExtractor` and `OcrExtractor` preserve original PDFs/images in app-private storage (`filesDir/pdfs/` and `filesDir/images/`), extract word coordinates, and render live 60fps `Canvas` bionic overlays in `ReaderScreen`.
- `ArticleRepository` deduplicates saved/recent documents by URL or content hash while logging individual sessions in Room.

## Known limitations

- Pages behind a paywall or login that block extraction in `ArticleExtractor` are best read directly in the **In-App Bionic Web Browser**.
- PDF text overlay requires selectable text in the PDF; scanned PDFs without embedded text should be run through the image OCR pipeline.
- **Pdf Preview zoom** currently scales page cards vertically and does not yet support full two-axis horizontal panning.
- **On-Screen Text Reader** (`BionicAccessibilityService`) relies on app-reported accessibility nodes and may be inconsistent on complex layouts.

## Troubleshooting

| Problem | Fix |
|---|---|
| Unresolved reference or stale IDE errors before commit | Run *File > Sync Project with Gradle Files*, then *File > Reload All from Disk*, or *File > Invalidate Caches > Invalidate and Restart* |
| "SDK location not found" | Open the project in Android Studio (it writes `local.properties`), or set `sdk.dir` in that file to your SDK path |
| Emulator shows a black screen | In *Device Manager*, edit the device, *Show Advanced Settings*, set **Graphics** to **Software**, then **Cold Boot Now** |
| "Pixel is already running as process …" | End the leftover `qemu-system` / `emulator` process in Task Manager, then *Cold Boot Now* in Device Manager |
| App crashes on launch with a class-not-found error | Make sure the manifest's `android:name` is `com.example.bionic.MainActivity` and `application` uses `com.example.bionic.BionicApplication` |
| Gradle can't download the JDK or dependencies | Check your internet connection or proxy, then sync again |

Note: the code package is `com.example.bionic`, while the installed app id is `com.example.bionicreader` (set by `applicationId` in `app/build.gradle.kts`). The two are allowed to differ.
