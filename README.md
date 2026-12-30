# NovelAI Input Support for Android

![Platform](https://img.shields.io/badge/platform-Android%2015%2B-3DDC84?logo=android&logoColor=white)
![API](https://img.shields.io/badge/API-35%E2%80%9337-3DDC84)
![Language](https://img.shields.io/badge/language-Java%2021-orange?logo=openjdk)
![Gradle](https://img.shields.io/badge/Gradle-9.9.3-02303A?logo=gradle)
![License](https://img.shields.io/badge/license-Apache--2.0-blue)
[![Google Play](https://img.shields.io/badge/Google%20Play-available-414141?logo=googleplay)](https://play.google.com/store/apps/details?id=com.github.tand0.naiview)

An Android companion app for [NovelAI](https://novelai.net/) image generation. Build and manage
prompts as a tree, then browse generated images and read the prompts embedded in them.

Get it on Google Play: <https://play.google.com/store/apps/details?id=com.github.tand0.naiview>

## Features

| Area | What it does |
| --- | --- |
| **Main screen** | Has buttons for the settings, prompt tree, prompt editor, image viewer, explorer, memo and calculator, and shows the app log. Also receives images shared from other apps. |
| **Settings** | Chooses whether loading an image copies the prompt, the NovelAI generation settings and the seed from its metadata, and sets continuous and random music playback. Also has buttons for the privacy policy, issue reports and open source licenses. |
| **Open source licenses** | Lists this app and the open source libraries it contains, with each notice and full license text. Opened from the settings screen. |
| **Prompt tree** | Puts prompt fragments in a tree and builds the final prompt from it. Saves or loads the tree in app storage or as a JSON file. |
| **Suggestions** | Edits the text and the type of each tree item. |
| **Prompt editor** | Edits the base, character 1 and character 2 prompts, each with a positive (OK) and an undesired (NG) tab. |
| **Image viewer** | Opens images, including ones shared from other apps, and reads the prompts in their PNG/JPEG metadata. |
| **Image list** | Lists the device's images from the media store, newest first. |
| **Moving image viewer** | Animates the current image with effects: vibration, mesh deformation, concentrated lines, sparkles and a color filter. Opened from the image viewer. |
| **Explorer** | Shows the folders that hold images or music as a tree, and plays music in the background. |
| **Memo & calculator** | A simple note list and a calculator. |

## Requirements

### Device

- Android 15 (API 35) or later

### Build

| Tool | Version |
| --- | --- |
| JDK | 21 (JetBrains Runtime, as bundled with Android Studio) |
| Gradle | 9.9.3 (through the Gradle wrapper) |
| Android Gradle Plugin | 9.6.0-rc01 |
| Android SDK | Platform 37.1 (`compileSdk` / `targetSdk` 37), Build Tools 37.0.0 |
| Java language level | 21 |

The Gradle daemon asks for JetBrains JDK 21 (`gradle/gradle-daemon-jvm.properties`). If that JDK
is not installed, Gradle downloads it automatically.

## Build

```bash
git clone https://github.com/Tand0/NovelAI_input_support_android.git
cd NovelAI_input_support_android

# Debug build
./gradlew assembleDebug

# Release build (R8 shrinking enabled)
./gradlew assembleRelease
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Sample prompt tree

[`data_jp.json`](data_jp.json) is a sample prompt tree, with item names in Japanese, for the
prompt tree screen (`TreeActivity`). To use it, copy the file to the device, open the prompt
tree screen, tap **Load** and choose the file. Loading replaces the current tree.

The top-level items match the prompts that the tree builds:

| Item | Contents |
| --- | --- |
| Prompt | Base prompt: artist names, location, quality and rating |
| Character 1 prompt | Character 1 prompt: character name, face, clothes, hair and eyes, and more |
| Character 2 prompt | Character 2 prompt |
| Negative prompt | Undesired content for the base prompt |
| Character 1 negative prompt | Undesired content for character 1 |
| Character 2 negative prompt | Undesired content for character 2 |

> [!NOTE]
> The sample includes NSFW items.

## Project structure

```text
app/src/main/java/com/github/tand0/naiview/
├── *.java      Application class, main, settings, tree and suggest activities
├── license/    Open source license screen
├── data/       Tree data model
├── adapter/    List adapters for the tree and suggestions
├── prompt/     Prompt editor (activity, tab fragments, PromptType)
├── image/      Image viewer, image list and metadata handling
├── miviewer/   Moving image viewer
├── explorer/   Media explorer and music playback service
└── memo/       Memo list and calculator
```

### Libraries

The app bundles the libraries below. All of them are listed, with their notices and full license
texts, on the open source license screen.

| Library | Use | License |
| --- | --- | --- |
| [Apache Commons Imaging](https://commons.apache.org/proper/commons-imaging/) | Reads image metadata | Apache-2.0 |
| [JSpecify](https://jspecify.dev/) | Nullness annotations | Apache-2.0 |
| [AndroidX](https://developer.android.com/jetpack/androidx) (AppCompat, Preference and others) | UI and app components | Apache-2.0 |
| [Material Components for Android](https://github.com/material-components/material-components-android) | UI components | Apache-2.0 |

These libraries come in as dependencies of the ones above:

| Library | License |
| --- | --- |
| [Apache Commons IO](https://commons.apache.org/proper/commons-io/), [Apache Commons Lang](https://commons.apache.org/proper/commons-lang/) | Apache-2.0 |
| [Kotlin Standard Library](https://kotlinlang.org/), [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines), [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | Apache-2.0 |
| [JetBrains Java Annotations](https://github.com/JetBrains/java-annotations) | Apache-2.0 |
| [Guava ListenableFuture](https://github.com/google/guava) | Apache-2.0 |
| [Error Prone Annotations](https://github.com/google/error-prone) | Apache-2.0 |

When you add or change a dependency, also update `ENTRIES` in
`license/OssLicenseActivity.java` and this list.

## Privacy policy

The full policy is in [doc/privacy-policy.md](doc/privacy-policy.md). In short:

- **Free software.** The app is distributed under the Apache License 2.0 and comes with no warranty. Use it at your own risk.
- **No ads and no tracking.**
- **No camera access.**
- **Storage.** The app reads images and music that you choose or that are in the media store. It writes images and prompt trees (JSON) only to files you choose. Settings, prompts and memos stay in the app's own storage on the device.
- **Network.** The app does not talk to the NovelAI API or any other server. Versions up to 1.0.132 declare the `INTERNET` permission but do not use it; later versions do not have it. The privacy policy and issue report buttons open GitHub pages in your browser.
- **Personal data.** The app collects and sends no personal information beyond what is listed above.

## License

Copyright T.Ando

Licensed under the [Apache License, Version 2.0](LICENSE).

Versions released before the switch to Apache-2.0 were distributed under the
GNU Lesser General Public License v2.1, and those copies stay under that license.

