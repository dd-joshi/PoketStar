# StarPocket 1.3.1: Wi-Fi-only patch

This report describes the preserved 1.3.1 artifact. The active source is now [1.3.3](../shared-phones-1.3.3.md), with shared screens, PIN-protected parent access on both phones and protocol 4 for linked-phone child actions. Both phones must run 1.3.3. The byte-identical UI/resource checks below apply to the 1.3.1 artifact.

Version code 6, based on the restored 1.3 source. All 29 UI and resource files match the pre-patch integrity manifest, and the compiled Android resource table is identical to the original 1.3 APK. Screens, text, task sizing, button styling and navigation remain the 1.3 versions. Android package version metadata identifies this patch as 1.3.1; the unchanged in-app About text still identifies the 1.3 series.

## Scope

- Ten-minute, single-use pairing codes generated with the platform secure random generator. Six failed code attempts trigger a one-minute backoff. Successful pairing rotates the token and binds it to the parent device ID.
- Existing valid tokens migrate to device binding on their first successful exchange. Expired legacy codes require generation of a fresh code using the existing Settings button. Protocol 3 prevents mixed-version exchanges; **update both phones**.
- Stable full-UUID command IDs, persistent deduplication and per-entity configuration preconditions. A stale queued edit cannot restore an archived task/reward. Rejected edits are acknowledged without applying them; the current master snapshot replaces the stale preview. The existing sync failure message is used for review/storage/version errors.
- Serialized pairing/sync, bounded 100-action batches, a 1 MiB request limit and a 32 MiB response limit. Commands queued after a request starts remain queued for their next sync. A lost response can be retried without repeating committed changes.
- Atomic JSON persistence before publishing state or acknowledging changes. Failed writes leave state and pending commands intact. Repository monitors provide the mutual exclusion required by [Android AtomicFile](https://developer.android.com/reference/android/util/AtomicFile).
- Complete bounded HTTP request parsing, schema/version checks, truncated/oversized-message rejection, read timeouts, redirect rejection and validation of incoming snapshots. Network destinations and discovery responses are restricted to private/local addresses. Discovery probes interface broadcast addresses and gathers all valid responses rather than stopping at the first.

The existing transport is **unencrypted HTTP over LAN**. Token/device binding and local-address checks do not provide transport encryption. This limitation remains relevant on an untrusted network; see [Android’s network-security configuration guidance](https://developer.android.com/privacy-and-security/security-config#CleartextTrafficPermitted). The patch makes no claim to protect credentials or content from someone observing that LAN.

## Verification

- Build and lint pass. 52 JVM tests and ten Android instrumentation tests cover the original 1.3 user flows and the new sync safeguards.
- The interrupted-response test commits the first 100 of 137 commands, loses the response, then retries and drains the original queue. The final balance is exactly 137 points, with no duplicate credits.
- Pairing expiry, single use, binding, token migration, concurrent replay, stale task edits, failed master commits, failed parent acknowledgements and storage recovery are exercised with isolated fixture storage.
- [UI baseline hashes](ui-baseline.json), [build log](build.log), [Android results](android-tests.log) and [screenshots](wifi-patch/) provide the evidence. Fixture tests run only on the QA emulator, never household phones.

Phone installation and live two-phone Wi-Fi testing are deferred at the user’s request. Android/Family Link background restrictions are unchanged and have not been retested on physical devices for this patch.

The deliverable is [StarPocket-1.3.1.apk](../../dist/StarPocket-1.3.1.apk). Installation and final artifact checks are recorded in `checks.json`. Source archives for the restored 1.3 baseline and rejected 1.4 experiment remain outside the workspace. No caches or household data are deleted.
