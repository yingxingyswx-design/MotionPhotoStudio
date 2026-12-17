# Motion Photo Studio (MPS)

An Android Kotlin + Jetpack Compose project for wrapping an MP4 video and a JPEG cover frame
into a Google-style Motion Photo file.

## Requirements

- Android SDK **37** (`compileSdk = 37`)
- JDK 17
- Gradle **9.8.2** (wrapper included)
- Internet access on the first Gradle sync to download dependencies

The dependency set (Compose 1.12 / Material3 1.5.0) requires **Android Gradle Plugin 9.1.0** and
`compileSdk 37`. AGP 9 has built-in Kotlin support, so the `org.jetbrains.kotlin.android` plugin is
intentionally not applied.

## Build

```bash
./gradlew :app:assembleDebug
```

Or open the folder in Android Studio / Android Studio with AGP 9.1 support and use
`Build > Build Bundle(s) / APK(s) > Build APK(s)`.

The debug APK is created at:

`app/build/outputs/apk/debug/app-debug.apk`

## Current implementation

- Imports MP4 through Android's Storage Access Framework.
- Extracts a still frame at a user-selected timestamp.
- Encodes a JPEG cover.
- Inserts an XMP APP1 segment with Camera MotionPhoto metadata and a Container directory.
- Appends the original MP4 bytes.
- Exports using the `.MP.jpg` filename pattern.

## UI and design constraints

The UI uses Jetpack Compose Material 3 components only. See `design/FIGMA_HANDOFF.md` for the
Figma frame, tokens, component inventory, and interaction states.

The brand blue is fixed. Dynamic color and user-facing color customization are intentionally
disabled. Light/dark tonal schemes are defined in code.

## Important compatibility note

Motion Photo readers vary. This project follows Android's published Motion Photo container
structure, but recognition can still differ across gallery apps and device vendors. Validate
exported files with the target gallery app and a few representative MP4 files before release.

The current version accepts MP4 input only and copies the source video stream without transcoding.

## License

MIT — see [LICENSE](LICENSE).
