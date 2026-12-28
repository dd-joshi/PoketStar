# Source and phone rollback to StarPocket 1.3

This report records the restored 1.3 baseline. Later patches add [Wi-Fi safeguards](../wifi-patch/README.md), [language switching](../language-patch/README.md) and [shared screens with parent PIN access on both phones](../shared-phones-1.3.3.md). The active source is now 1.3.3, retaining the original sizing and theme. The restoration details below describe the historical 1.3 baseline.

At this restoration checkpoint, the repository source was restored to **1.3, version code 4**. This was a source rollback as well as an APK rollback: the build produced the earlier interface, without the 1.4 language switch, larger button wrappers, expanded sync cards or approval-correction screens.

No Git repository existed. Before restoration, a source ZIP and per-file integrity manifest were created and verified at `D:/Lab/StarPocket-source-backups/StarPocket-1.4-source-20261227-175856.zip`. The recorded public file edits were reversed in an isolated staging directory, reviewed and tested before replacing active files. Ten files introduced by 1.4 were removed from active source. Historical reports and screenshots were retained.

The recovered production code uses the original 1.3 behaviour. One existing mission unit test was made date-independent by passing its fixed fixture date explicitly; it had begun failing when the calendar moved past 26 December. No production date rule was changed.

Validation:

- Build and Android lint pass; 44 JVM tests pass.
- Four original Android instrumentation tests pass on the rebuilt source, including task state feedback, parent review, rewards, setup/PIN, interest and queued sync edits.
- The rebuilt manifest and Android resource table are byte-identical to the original 1.3 APK. All 1,707 application method signatures are present with no additions or removals. The rebuilt APK is not claimed to be byte-identical: some generated Compose code and debug metadata differ. The restored task and parent layouts were inspected against the original screenshots.
- [Active-source integrity manifest](source-manifest.json), [main build log](repo-build.log), [Android tests](restored-source-tests.log), [rebuilt screenshots](restored-source/).

Phone installation status is recorded in [checks.json](checks.json). The Motorola has the exact original 1.3 APK installed and launched, with its saved-data files unchanged before launch. The OPPO rollback requires its USB connection. Private safety copies are stored under the ignored `build/rollback-1.3` directory. Caches were not deleted.

The original approved binary remains [StarPocket-1.3.apk](../../dist/StarPocket-1.3.apk). Use the source snapshot ZIP for future recovery when Git history is unavailable; this restoration does not create historical Git commits.
