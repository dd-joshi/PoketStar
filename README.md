# StarPocket

**Everyday tasks → points → rewards or savings.**

An offline Android points-and-rewards app for children, with parent approval, a reward store and an English/Gujarati interface. Use one phone for up to four profiles, or connect another phone to the same profiles over home Wi-Fi. Both phones open the same home screen.

### [Download Android APK · v1.3.3](https://github.com/dd-joshi/PoketStar/releases/download/v1.3.3/StarPocket-1.3.3.apk)

[Release notes](https://github.com/dd-joshi/PoketStar/releases/tag/v1.3.3) · [All downloads](https://github.com/dd-joshi/PoketStar/releases) · [Setup](#getting-started) · [Build from source](#build-from-source)

| | |
|---|---|
| Android | 8.0 or newer |
| Current version | 1.3.3 · version code 8 |
| Languages | English and ગુજરાતી; Gujarati is the default |
| Accounts | No sign-in or app-hosted cloud account |
| Download | Tested development APK, debug-signed |

The APK and its checksum are attached to the GitHub release. No build tools are needed to install the download.

**Install 1.3.3 on both phones before syncing.** Install over the existing app to retain profiles, points and settings.

## What it does

- **Daily tasks:** children tap completed work; the parent reviews and approves points.
- **Separate profiles:** up to four children, each with their own tasks, points and rewards.
- **Reward store:** children request rewards; parents approve and fulfil them. Pending requests reserve the required points.
- **Savings:** keep points for later and optionally add weekly interest.
- **Same home on both phones:** choose a child profile or switch English/ગુજરાતી from the profile picker on either phone.
- **Parent controls:** the same four-digit family PIN protects the parent dashboard on both phones. Parent access locks again when the app goes into the background.
- **Offline use:** tasks and saved changes work locally. The linked phone queues changes and syncs when both devices are reachable on the same Wi-Fi.

## A look inside

<table>
  <tr>
    <th>Today's tasks</th>
    <th>Reward store</th>
    <th>Parent dashboard</th>
  </tr>
  <tr>
    <td><img src="docs/language-patch/language-check/31-child-en.png" width="220" alt="Completed task with clear feedback and pending parent approval"></td>
    <td><img src="docs/language-patch/language-check/32-store-en.png" width="220" alt="Reward store showing a reward and its point cost"></td>
    <td><img src="docs/language-patch/language-check/33-parent-en.png" width="220" alt="Parent dashboard with separate child profiles"></td>
  </tr>
</table>

Screenshots use test profiles. Saved task and reward names keep the language in which they were entered.

## Getting started

### Install

1. Download [StarPocket-1.3.3.apk](https://github.com/dd-joshi/PoketStar/releases/download/v1.3.3/StarPocket-1.3.3.apk) from this repository's release.
2. Open it on your Android phone and follow the installation prompts. If asked, allow installation from the browser or file manager used to open the APK.
3. Open StarPocket. Choose **Set up profiles** on the first phone, or **Connect to existing profiles** on another phone.

Use the same APK on both phones. For an update, install over the existing app using the same signing certificate; uninstalling can remove local app data.

### Use one phone

Choose **Set up profiles**, create the profiles and set a four-digit parent PIN. Starter tasks and rewards are optional. Use **Parent access** from the profile picker to review tasks and manage settings.

### Connect another phone

1. Install 1.3.3 on both phones and connect them to the same home Wi-Fi. Keep both apps open while pairing.
2. On the phone already holding the profiles, open **Parent access → Settings**, enter the family PIN and generate a pairing code.
3. On the other phone, choose **Connect to existing profiles**, find the first phone and enter the six-digit code.
4. Both phones now show the same profile picker and child screens. Enter the same family PIN to open the parent dashboard on either phone.
5. The linked phone refreshes while open and syncs after changes. You can also use **Parent access → Sync** on that phone. Offline edits stay queued until a successful sync.

Existing paired phones keep their profiles and pairing details after the update. This version uses sync protocol 4, so older versions must be updated on both devices.

Pairing codes expire after ten minutes and are single-use. Generate a new one if needed. If discovery cannot find the phone, use **Enter connection details** with its local IP address and sync port; the default port is `45871`.

### Choose a language

Use **English / ગુજરાતી** at the bottom of the profile picker on either phone, or open **Settings → Language**, to switch the whole interface. Language switches are also available during setup and pairing. Each phone remembers its own choice.

ગુજરાતી: **સેટિંગ → ભાષા** પરથી English અથવા ગુજરાતી પસંદ કરો. ભાષા બદલવાથી પ્રોફાઇલનાં નામ, કામનાં નામ કે પોઇન્ટ બદલાતા નથી.

## Storage and Wi-Fi sync

StarPocket stores app data locally and does not use an app-hosted cloud service. Android's own device-backup settings may still apply.

Local sync currently uses **unencrypted HTTP over LAN**; use a trusted home network. Pairing tokens are bound to the parent device, and queued changes use stable IDs and atomic persistence to avoid repeating points after a retry. See the [Wi-Fi implementation report](docs/wifi-patch/README.md) for details.

If sync stays pending, open both apps, check that they share the same Wi-Fi and try **Sync** again. Check notification and background-app permissions on managed phones. This version's physical two-phone testing remains pending; its automated sync checks ran on an emulator.

## Build from source

Built with **Kotlin and Jetpack Compose**. Requirements: **JDK 21** and **Android SDK 35**.

```sh
git clone https://github.com/dd-joshi/PoketStar.git
cd PoketStar
```

Set the SDK location in an untracked `local.properties` file. The project currently specifies a Windows JDK path in `gradle.properties`; update `org.gradle.java.home` for your machine, or remove that property and use a suitable `JAVA_HOME`.

Windows:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

macOS / Linux:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. A locally built APK may have a different signing certificate from the downloadable build.

### Verification

The verified build passes **60 JVM tests and 13 Android instrumentation tests**, with zero Android lint errors. Tests cover both phone roles, shared screens, parent PIN gating and background locking, task approval, rewards, savings, language switching, persistence and sync retries.

The [shared-phone update report](docs/shared-phones-1.3.3.md) records the changes, tests and screenshots.

To run the complete Android checks from Windows, start a QA emulator and replace the serial below with its ADB serial:

```powershell
.\tools\Run-Qc.ps1 -Serial emulator-5556
```

Instrumentation tests use fixture data and are restricted to emulators. Build outputs, local caches, signing keys and household phone records are excluded from Git.

## Release integrity

The release contains the verified APK and its [SHA-256 checksum file](https://github.com/dd-joshi/PoketStar/releases/download/v1.3.3/StarPocket-1.3.3.apk.sha256).

<details>
<summary>Expected APK SHA-256</summary>

```text
8e8182bfe73b8b9a597ca72a44ca66d8c0747cc5c3bc0e31f6ba2444b05cc933
```

</details>

For implementation and test evidence, see the [language report](docs/language-patch/README.md) and [Wi-Fi report](docs/wifi-patch/README.md).
