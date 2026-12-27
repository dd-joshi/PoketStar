# StarPocket 1.3.2 — publication QC

Checked on 27 December 2026. The application remains version **1.3.2**, version code **7**, package `com.lab.gharboard`. No application code or UI changes were made for publication.

## Results

| Check | Result |
|---|---|
| Fresh build | Passed; all 80 Gradle tasks executed |
| JVM tests | 52 passed; zero failures, errors or skips |
| Android instrumentation | 11 passed on the QA emulator |
| Lint | Zero errors; 19 maintenance warnings and six hints |
| Release resource IDs | All 478 match the rebuilt instrumentation target |
| Release artifact | Exact downloadable APK installed and tested |
| Signature and checksum | Verified |
| Repository review | No credential-pattern or household-device-identifier findings in tracked Git history |

The emulator tests cover setup and parent PIN access, task reporting and approval, reward holds and redemption, savings and interest, language switching and persistence, offline queues, failed writes, pairing safeguards and interrupted-response retries. English task/reward screens and Gujarati settings were also visually sampled. Test fixtures were restricted to the QA emulator.

The repository review covered 163 existing tracked files and both pre-publication commits. Local caches, signing keys, APK build outputs, household device captures and device installation records remain excluded from Git. The APK is distributed separately through GitHub Releases.

## Verified APK

- File: `StarPocket-1.3.2.apk`
- Size: 10,594,191 bytes
- Minimum Android version: 8.0 / API 26
- Distribution: development preview, debug-signed

SHA-256:

```text
cf3073684e9b080b1d6985e08d549ae07e68a5bd9ef1c170fd99793a41948911
```

## Scope and limitations

This pass verifies the published artifact and the automated emulator flows. Physical two-phone Wi-Fi behaviour and managed-phone background restrictions have not been retested for this patch. LAN sync remains unencrypted HTTP, as documented in the README. This is a preview build, not a production-hardening assessment.

See the [download and setup instructions](../README.md), [language checks](language-patch/README.md) and [Wi-Fi implementation report](wifi-patch/README.md).
