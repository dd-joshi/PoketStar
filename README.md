# StarPocket 1.3.2 — language patch

English/Gujarati interface switching and reviewed wording are restored on the tested 1.3.1 Wi-Fi baseline. The original 1.3 task sizing, typography, button styling and theme are retained. This update does not include a UI/UX redesign.

[Build APK](#build-and-verify) · [Language verification](docs/language-patch/README.md) · [Wi-Fi baseline](docs/wifi-patch/README.md) · [1.3 recovery report](docs/rollback-1.3/README.md)

## Language

- Switch the whole interface from Settings → Language. Compact switches are also available during setup, pairing and on the profile picker.
- The selected language is saved on each phone and applies immediately, including navigation, messages and the existing sync notification. Gujarati is the default.
- Parent-facing wording replaces informal labels such as “Pappa mode”. Stored task and reward names, profile names and point values remain as entered.

## Wi-Fi behaviour

- Pairing codes expire after ten minutes, are single-use and have a retry backoff. The token is bound to the parent device. Generate a fresh code using the existing Settings control when needed.
- Existing valid pairing tokens acquire device binding on the first successful sync. Versions 1.3.1 and 1.3.2 both use protocol 3; older versions require updating for this sync protocol.
- Offline edits retain stable action IDs. Retries do not repeat credits or deductions. Configuration revisions prevent stale offline edits from restoring archived tasks or rewards.
- Large queues are sent in bounded batches. Changes added during a request remain queued. Acknowledgements are saved only after the master commits its state, and the parent saves its new snapshot before clearing sent edits.
- Discovery checks local broadcast interfaces and lists matching LAN responses. Connections use literal private/local addresses, reject redirects and validate message versions, schemas and size limits.

The transport remains unencrypted LAN HTTP. Use a trusted home network.

## Build and verify

Use JDK 21 and Android SDK 35. On another machine, set the SDK path in the untracked `local.properties` and update `org.gradle.java.home` in `gradle.properties` for its JDK location. APKs, local caches, phone captures and device installation records are not versioned.

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

52 JVM tests and 11 emulator instrumentation tests pass. They cover the original flows, Wi-Fi persistence/retries, live language switching, saved language preference and preservation of user content. Android lint reports zero errors. `.\tools\Run-Qc.ps1 -Serial emulator-5556` runs the complete suite; fixtures are restricted to a QA emulator.

The active build is `app/build/outputs/apk/debug/app-debug.apk`, version 1.3.2 / code 7. Installation is deferred at the user's request. Original APKs and verified source ZIPs are retained; source backups are outside the project in `D:/Lab/StarPocket-source-backups`. Caches and household phone data are preserved.
