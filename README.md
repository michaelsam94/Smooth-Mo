# Smooth-Mo

[![Build](https://img.shields.io/badge/build-not%20configured-lightgrey)](#testing)
[![License](https://img.shields.io/badge/license-not%20configured-lightgrey)](#license)
[![Version](https://img.shields.io/badge/version-1.0.2-blue)](app/build.gradle.kts)
[![Coverage](https://img.shields.io/badge/coverage-not%20configured-lightgrey)](#testing)
[![Last commit](https://img.shields.io/github/last-commit/michaelsam94/Smooth-Mo)](https://github.com/michaelsam94/Smooth-Mo)
[![Issues](https://img.shields.io/github/issues/michaelsam94/Smooth-Mo)](https://github.com/michaelsam94/Smooth-Mo/issues)

Smooth-Mo is an Android app for creating smoother slow-motion video exports on device. It helps mobile creators pick a
local video, choose an output frame-rate target, monitor background processing, and preview or share the result. The
repository also includes Google Play listing assets for release preparation.

Demo link: Not configured in this repository.

<table>
  <tr>
    <td><img src="play-store/phone/01_dashboard.png" alt="Smooth-Mo dashboard" width="220"></td>
    <td><img src="play-store/phone/02_configure.png" alt="Smooth-Mo configuration screen" width="220"></td>
    <td><img src="play-store/phone/04_result.png" alt="Smooth-Mo result screen" width="220"></td>
  </tr>
</table>

## Project Overview

Smooth-Mo targets people who want quick mobile video smoothing without sending footage to a remote service. The app uses
Jetpack Compose for the workflow, Room for local job history, Media3 for result preview, and WorkManager foreground work
for longer processing jobs. A sibling `Smooth-Mo-pv` repository in the parent workspace provides the static privacy
policy site used for Google Play and Netlify deployment.

## Key Features

- 🎬 Import local videos through Android's system media picker and content URI flow.
- ⚙️ Configure 60 FPS or 120 FPS output targets before starting a processing job.
- 🐢 Enable 2x to 4x slow-motion mode with timestamp stretching for video samples.
- 🔔 Track foreground WorkManager progress with in-app stages and system notifications.
- 💾 Persist queued, processing, completed, and failed jobs with Room.
- ▶️ Preview completed results with AndroidX Media3 ExoPlayer.
- 📤 Export completed MP4 files into `Movies/SmoothMo` through MediaStore.
- 🛍️ Maintain Play Store screenshots, feature graphics, and listing copy in `play-store/`.

## Architecture Overview

```mermaid
flowchart TD
    User["Android user"] --> UI["Jetpack Compose screens"]
    UI --> VM["Presentation ViewModels"]
    VM --> UseCases["Domain use cases"]
    UseCases --> Contracts["Repository and scheduler contracts"]
    Contracts --> Room["Room database"]
    Contracts --> Media["Metadata and MediaStore repository"]
    UseCases --> Scheduler["WorkManagerScheduler"]
    Scheduler --> Worker["InterpolationWorker"]
    Worker --> LiteRt["LiteRT / TensorFlow Lite hook"]
    Worker --> Writer["VideoOutputWriter"]
    Writer --> Cache["Cache MP4 output"]
    UI --> Player["Media3 preview"]
    UI --> Share["Export and share actions"]
    Share --> Gallery["Movies/SmoothMo"]
```

The app follows a small clean-architecture layout:

- `presentation` contains Compose screens, navigation, ViewModels, UI state, and share actions.
- `domain` contains video job models, repository contracts, scheduler contracts, and use cases.
- `data` contains Room persistence, metadata extraction, WorkManager scheduling, interpolation hooks, and output writing.
- `play-store` contains release artwork and listing text for Google Play preparation.

Request and data flow:

1. The user picks a video and chooses interpolation settings.
2. `EnqueueJobUseCase` stores a `VideoJob` in Room and schedules unique WorkManager work.
3. `InterpolationWorker` reads the job, updates progress, writes a cache MP4 result, and marks the job complete.
4. The result screen observes Room, previews the output, and exports it to `Movies/SmoothMo` when requested.

Design patterns include repository interfaces, use-case classes, a simple application container, Room type converters,
foreground WorkManager jobs, and Compose state collection through ViewModels.

## Tech Stack & Libraries

| Layer | Technology | Version | Purpose |
| --- | --- | --- | --- |
| Mobile platform | Android SDK | min 24, target 36, compile 36.1 | Native Android runtime |
| Language | Kotlin | 2.2.10 | App implementation |
| Build system | Gradle Wrapper | 9.5.1 | Reproducible local builds |
| Android plugin | Android Gradle Plugin | 9.1.1 | Android module builds |
| UI | Jetpack Compose BOM | 2024.09.00 | Declarative app UI |
| Material UI | Material 3 | BOM-managed | Components and theming |
| Navigation | Navigation Compose | 2.8.9 | Screen routing and deep links |
| Persistence | Room | 2.7.0 | Local video job database |
| Background work | WorkManager KTX | 2.9.1 | Foreground processing jobs |
| Video playback | AndroidX Media3 | 1.10.1 | Result preview playback |
| ML runtime | Google AI Edge LiteRT | 1.4.2 | On-device interpolation model hook |
| Images | Coil Compose | 2.7.0 | Compose image loading support |
| Serialization | Moshi | 1.15.2 | Type conversion and JSON utilities |
| HTTP client | OkHttp / Retrofit | 4.10.0 / 2.12.0 | Available networking stack |
| Unit testing | JUnit | 4.13.2 | JVM tests |
| Android testing | Robolectric | 4.16.1 | Host-side Android tests |
| Screenshot testing | Roborazzi | 1.59.0 | Compose screenshot capture |
| Secrets | Secrets Gradle Plugin | 2.0.1 | Local `.env` value injection |

## Prerequisites

- macOS, Linux, or Windows with Android Studio installed.
- JDK 17 or newer.
- Android SDK API 36 installed.
- Android emulator or physical Android device for manual testing and instrumented tests.
- Optional Netlify account for the sibling `Smooth-Mo-pv` privacy-policy site.

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `GEMINI_API_KEY` | No current app code path found | `MY_GEMINI_API_KEY` in `.env.example` | Legacy AI Studio secret entry. |
| `KEYSTORE_PATH` | Release builds only | `my-upload-key.jks` | Upload keystore path for release signing. |
| `STORE_PASSWORD` | Release builds only | Not configured | Release keystore password. |
| `KEY_PASSWORD` | Release builds only | Not configured | Release key password. |

## Installation & Setup

1. Clone the repository:

```bash
git clone https://github.com/michaelsam94/Smooth-Mo.git
cd Smooth-Mo
```

2. Create a local environment file from the sample:

```bash
cp .env.example .env
```

3. Inspect the Gradle runtime and available tasks:

```bash
./gradlew --version
./gradlew tasks
```

4. Build a debug APK:

```bash
./gradlew :app:assembleDebug
```

5. Install the debug APK on a connected device or emulator:

```bash
./gradlew :app:installDebug
```

Database setup: Not required manually. Room creates the local `smoothmo_database` database on the device at runtime.

Development server: Not applicable for the Android app. The sibling privacy-policy site can be previewed with a static
file server from its own repository.

## Configuration

Android app configuration lives in:

- `app/build.gradle.kts` for package name, SDK versions, signing, Compose, and dependencies.
- `gradle/libs.versions.toml` for dependency and plugin versions.
- `.env` for values read by the Secrets Gradle Plugin.
- `app/src/main/AndroidManifest.xml` for permissions, the launcher activity, deep links, FileProvider, and foreground
  service metadata.
- `play-store/` for app icon, feature graphic, screenshots, and listing descriptions.

Most Gradle, manifest, dependency, and signing changes require a rebuild. Runtime permission changes may require
uninstalling and reinstalling the app during local testing.

## Usage / Quick Start

### Build and Run the Android App

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

After installation, open Smooth-Mo on the device, choose a video, select 60 FPS or 120 FPS, optionally enable slow-motion,
and start processing.

### Run Tests Locally

```bash
./gradlew testDebugUnitTest
```

This runs the JVM, Robolectric, and Roborazzi tests under `app/src/test`.

### Build Store Assets Into a Release Workflow

```bash
ls play-store
ls play-store/phone
ls play-store/tablet
```

Use the checked-in feature graphic, app icon, phone screenshots, tablet screenshots, and `listing-descriptions.md` when
preparing the Google Play listing.

## API Reference

Not applicable. Smooth-Mo does not expose a public HTTP API, CLI API, SDK API, or local service endpoint.

The app does define internal Kotlin contracts in `app/src/main/java/com/michael/smoothmo/domain/repository`:

| Contract | Purpose |
| --- | --- |
| `VideoRepository` | Stores, observes, updates, and deletes video jobs. |
| `MediaRepository` | Reads video metadata and exports completed videos to the gallery. |
| `JobScheduler` | Schedules and cancels background processing work. |

Internal deep link:

| Method | URL | Description |
| --- | --- | --- |
| Android intent view | `smoothmo://progress/{jobId}` | Opens the progress screen for a background job notification. |

Parameters: `jobId` is the Room/WorkManager job identifier generated when a job is enqueued.

Errors: invalid or missing job IDs open the progress route without a matching observed job.

## Project Structure

```text
.
├── README.md                         # Project documentation
├── app/
│   ├── build.gradle.kts              # Android app module configuration
│   ├── proguard-rules.pro            # Release shrinker rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Permissions, activity, FileProvider, foreground service
│       │   ├── java/com/michael/     # Kotlin app source
│       │   └── res/                  # Compose theme values, icons, XML provider config
│       ├── test/                     # JVM, Robolectric, and screenshot tests
│       └── androidTest/              # Instrumented Android tests
├── gradle/
│   ├── libs.versions.toml            # Dependency and plugin version catalog
│   └── wrapper/                      # Gradle wrapper files
├── play-store/
│   ├── feature-graphic.png           # Google Play feature graphic
│   ├── listing-descriptions.md       # Store listing copy
│   ├── phone/                        # Phone screenshots
│   └── tablet/                       # Tablet screenshots
├── .env.example                      # Local secret template
├── gradlew                           # Unix Gradle wrapper
├── gradlew.bat                       # Windows Gradle wrapper
└── settings.gradle.kts               # Gradle project settings
```

## Testing

Unit and host-side Android tests:

```bash
./gradlew testDebugUnitTest
```

Instrumentation tests on a connected device or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

Coverage command: Not configured. The repository does not include a JaCoCo, Kover, or Android coverage task.

Test locations and conventions:

- JVM, Robolectric, and Roborazzi tests live in `app/src/test/java`.
- Instrumented tests live in `app/src/androidTest/java`.
- Existing tests use JUnit 4 and behavior-focused Kotlin test names where helpful.
- Roborazzi screenshot tests write generated captures under the test screenshot output paths.

## Deployment

### Android App

Debug build:

```bash
./gradlew :app:assembleDebug
```

Release build:

```bash
KEYSTORE_PATH=/absolute/path/to/upload-key.jks \
STORE_PASSWORD="$STORE_PASSWORD" \
KEY_PASSWORD="$KEY_PASSWORD" \
./gradlew :app:assembleRelease
```

The release signing config expects key alias `upload`. Store distribution metadata and Play Console app setup are not
fully automated in this repository.

Health check: install the APK, select a short local video, run a processing job, preview the result, export it, and verify
that the output appears under `Movies/SmoothMo`.

### Privacy Policy Site

Not applicable inside this app repository. The static privacy-policy site lives in the sibling `Smooth-Mo-pv` repository
in the parent workspace and can be deployed separately to Netlify.

Docker and docker-compose: Not applicable. No Dockerfile or compose file is present.

## Contributing

1. Fork the repository and create a branch named `feature/<short-description>` or `fix/<short-description>`.
2. Use Conventional Commits such as `feat: add export progress state` or `fix: preserve shared video uri permissions`.
3. Run `./gradlew testDebugUnitTest` before opening a pull request.
4. Include screenshots or screen recordings for UI changes when practical.
5. Confirm that Android permissions, signing settings, and generated media behavior still match the intended release flow.

Style and lint rules:

- Kotlin source uses the existing package layout under `com.michael.smoothmo`.
- Keep presentation, domain, and data responsibilities separate.
- Prefer repository and use-case boundaries for behavior shared across screens.

`./docs/CONTRIBUTING.md`: Not configured. Add this file if the project needs a longer contribution guide.

## Roadmap

- [ ] Add a bundled `rife_mobile_int8.tflite` asset or document how to obtain the model.
- [ ] Replace the current frame-blending fallback with real frame interpolation when the model is available.
- [ ] Add configurable export destinations and output naming.
- [ ] Add automated coverage reporting for JVM and Robolectric tests.
- [ ] Automate Play Store release metadata upload from `play-store/`.

## License

Not configured. No `LICENSE` file or license field was found in the inspected app repository.

Copyright: Not configured in repository metadata.

## Acknowledgements & Credits

- Android Jetpack libraries: Compose, Room, WorkManager, Navigation, Media3, and DataStore.
- Google AI Edge LiteRT and TensorFlow Lite APIs for on-device interpolation support.
- Moshi, OkHttp, Retrofit, Coil, Robolectric, and Roborazzi for app infrastructure and testing.
- Netlify for simple static hosting of the sibling privacy-policy site.
