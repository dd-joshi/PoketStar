# StarPocket 1.3.2: language and wording

Version code 7 restores the English/Gujarati interface from the 1.4 work onto the verified 1.3.1 Wi-Fi baseline. Original 1.3 dimensions, typography, shapes and theme are retained. Only the compact language controls and interface copy are added; this is not a UI/UX pass.

## Included

- A persistent, device-wide English/Gujarati choice. Use Settings → Language, or the compact switch during setup, pairing and profile selection. The task header has no added controls or status information.
- Reviewed interface labels, prompts, validation messages, dates and notification wording. “Pappa mode” is now “Parent dashboard” / “વાલી નિયંત્રણ”; parent access is “Parent access” / “વાલી પ્રવેશ”.
- Switching applies immediately without recreating the activity. Entered names, navigation and pending form input survive a switch. Both languages are packaged for offline use.
- Task/reward titles, profile names, prices and stored family state are preserved. Saved Gujarati task text therefore stays Gujarati when the interface is English.

The point engine and Wi-Fi protocol/rules are byte-identical to the 1.3.1 baseline. The protocol remains version 3, compatible with 1.3.1. See the [Wi-Fi report](../wifi-patch/README.md) for scope and limitations, including the existing unencrypted LAN HTTP transport. Approval reversal and other 1.4 feature screens are not part of this language patch.

## Verification

- 208 strings per locale, with matching resource keys and format placeholders. No “Pappa mode” remains in interface resources.
- Existing dp/sp dimensions, typography references and corner shapes match the 1.3.1 source. Theme, starter tasks/rewards, core engine and sync rules are unchanged; see [copy audit](copy-audit.json).
- Build succeeds. All 52 JVM tests and 11 Android instrumentation tests pass. Android lint reports zero errors, with 19 warnings and six hints.
- Tests cover switching during setup with entered names, retaining the language after activity recreation, English/Gujarati screens, task reporting, parent review, reward values, Wi-Fi safeguards and unchanged family data after language selection.
- [Screenshots](language-check/) include normal font scale and explicitly named `large-text` captures at 150%. The normal captures were checked for wording and fit; no colour, layout or sizing redesign was made.
- Evidence: [build log](build.log), [Android results](android-tests.log), [artifact and backup checks](checks.json).

The deliverable is [StarPocket-1.3.2.apk](../../dist/StarPocket-1.3.2.apk). Phone installation and physical two-phone Wi-Fi testing remain deferred. The QA emulator used isolated fixtures; household phone data and all caches are preserved. A source-only ZIP with a verified SHA-256 manifest is retained outside the workspace; its path is recorded in `checks.json`.
