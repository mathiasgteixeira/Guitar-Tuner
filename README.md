# Guitar Tuner

A native Android chromatic guitar tuner built with Kotlin, Jetpack Compose, and Material Design 3. Designed for acoustic and electric 6-string guitars in **E Standard** tuning, using real-time microphone capture and the **YIN** fundamental frequency detection algorithm.

## Objective

Provide a fast, accurate, minimalist, and ad-free Android tuner that detects the fundamental frequency of plucked guitar strings in real time, displays pitch deviation in cents, and guides the user to tune up or down.

## Features

- **Real-time chromatic pitch detection** using `AudioRecord` and the YIN algorithm (resistant to harmonic/octave errors).
- **E Standard 6-string reference** (E2, A2, D3, G3, B3, E4 at A4 = 440 Hz) with automatic highlighting when a detected note matches one of the 6 standard strings.
- **Visual tuning gauge** from `-50` to `+50` cents with a `±5` cents green target zone and smooth animated pointer.
- **5-level tuning feedback**: Very Flat, Slightly Flat, In Tune (`±5` cents), Slightly Sharp, Very Sharp.
- **Noise & silence handling**: DC offset removal, RMS silence gating, confidence thresholding, and median + EMA smoothing.
- **Runtime permission & lifecycle handling**: Requests `RECORD_AUDIO` gracefully and stops audio capture when backgrounded.

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material Design 3 (Dark theme)
- **Architecture**: MVVM with `StateFlow`
- **Concurrency**: Kotlin Coroutines (`Dispatchers.IO` for capture, `Dispatchers.Default` for DSP)
- **Audio Capture**: Android `AudioRecord` (44,100 Hz with automatic 22,050 Hz fallback)
- **Pitch Detection**: YIN algorithm with parabolic interpolation
- **Build System**: Gradle 8.10.2 + Android Gradle Plugin 8.7.3

## Architecture

The project follows a clean separation of concerns:

- `audio/`: `AudioRecorder` (microphone capture via `AudioRecord`), `FrequencyDetector` (YIN pitch detection), and `AudioProcessor` (PCM normalization, median + EMA smoothing).
- `tuner/`: `TuningEngine` (frequency-to-note mapping, cents formula `1200 * log2(f / ref)`, status classification), `MusicalNote`, and `GuitarStrings`.
- `data/`: `TunerState` and `SignalState` immutable UI models.
- `viewmodel/`: `TunerViewModel` coordinating audio capture, DSP off the main thread, and `StateFlow` updates.
- `ui/`: Jetpack Compose Material 3 screens, custom `Canvas` `TuningMeter`, `StringSelector`, and `PermissionBanner`.

## Standard Tuning Reference (E Standard, A4 = 440 Hz)

| String | Note | Solfege | Frequency |
|---|---|---|---|
| 6th | E2 | Mi | 82.41 Hz |
| 5th | A2 | Lá | 110.00 Hz |
| 4th | D3 | Ré | 146.83 Hz |
| 3rd | G3 | Sol | 196.00 Hz |
| 2nd | B3 | Si | 246.94 Hz |
| 1st | E4 | Mi | 329.63 Hz |

## Environment Setup (Ubuntu)

To build this project on a fresh Ubuntu machine:

1. **Install JDK 21** (or JDK 17) and `unzip`/`curl`:
   ```bash
   sudo apt update && sudo apt install -y openjdk-21-jdk curl unzip
   ```
   *(Or extract Eclipse Temurin JDK 21 to `~/Android/jdk-21`.)*

2. **Install Android SDK Command Line Tools**:
   Download from [Android Developer Command Line Tools](https://developer.android.com/studio#command-line-tools-only) and extract to `~/Android/Sdk/cmdline-tools/latest`.

3. **Install SDK packages**:
   ```bash
   export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
   export ANDROID_HOME=$HOME/Android/Sdk
   export PATH=$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH

   yes | sdkmanager --licenses
   sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
   ```

4. **Configure `local.properties`** in the project root:
   ```properties
   sdk.dir=/home/<your-user>/Android/Sdk
   ```

## Build

```bash
./gradlew assembleDebug
```

The debug APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

## Install on a Physical Device (ADB)

1. Enable **Developer Options** and **USB Debugging** on your Android device.
2. Connect via USB and verify the device is detected:
   ```bash
   adb devices
   ```
3. Install the APK:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## Running Tests

Run all unit tests (synthetic sine waves, harmonic rejection, silence, noise, and tuning math):

```bash
./gradlew testDebugUnitTest
```

## Directory Structure

```text
guitar-tuner/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/guitartuner/app/
│       │   │   ├── MainActivity.kt
│       │   │   ├── audio/
│       │   │   │   ├── AudioProcessor.kt
│       │   │   │   ├── AudioRecorder.kt
│       │   │   │   └── FrequencyDetector.kt
│       │   │   ├── data/
│       │   │   │   └── TunerState.kt
│       │   │   ├── tuner/
│       │   │   │   ├── GuitarStrings.kt
│       │   │   │   ├── MusicalNote.kt
│       │   │   │   └── TuningEngine.kt
│       │   │   ├── ui/
│       │   │   │   ├── components/
│       │   │   │   │   ├── PermissionBanner.kt
│       │   │   │   │   ├── StringSelector.kt
│       │   │   │   │   └── TuningMeter.kt
│       │   │   │   ├── screens/
│       │   │   │   │   └── TunerScreen.kt
│       │   │   │   └── theme/
│       │   │   │       ├── Color.kt
│       │   │   │       ├── Theme.kt
│       │   │   │       └── Type.kt
│       │   │   └── viewmodel/
│       │   │       └── TunerViewModel.kt
│       │   └── res/
│       └── test/java/com/guitartuner/app/
│           ├── FrequencyDetectorTest.kt
│           └── TuningEngineTest.kt
├── gradle/wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── .gitignore
├── LICENSE
└── README.md
```

## Screenshots


<img width="360" height="780" alt="Screenshot_20261221_000852_Guitar Tuner" src="https://github.com/user-attachments/assets/0b2e4bcf-28ca-46b5-882a-1b7daa9d7552" />


<img width="360" height="780" alt="Screenshot_20261221_000857_Guitar Tuner" src="https://github.com/user-attachments/assets/03f5def0-e2a8-4e11-8650-64c4ee2bf42e" />


## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
