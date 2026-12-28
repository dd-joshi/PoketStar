# StarPocket 1.3.3 — shared screens and parent access

Both phones now open the same profile picker and use the same child screens. The English/ગુજરાતી switch stays at the bottom of the profile picker on either phone. Both parent dashboards require the family PIN, and leaving the app locks parent access again. Existing task sizing, typography and styling are retained.

The setup choices are now **Set up profiles** and **Connect to existing profiles**. Existing devices keep their stored setup, profiles, points, task/reward names, language preference and pairing details.

## Sync

- **Install 1.3.3 on both phones.** The new child-action commands use protocol 4. Older versions cannot sync with this version.
- The linked phone can report or withdraw a task, reveal a special task, request a reward and cancel its request. Commands describe the desired state, so retries cannot toggle a completed item back or credit it twice.
- Reward request IDs stay the same in the offline preview and on the main phone. A queued cancellation therefore refers to the correct request after syncing.
- A reward request is rejected if its configuration changed while the linked phone was offline. Existing storage-before-acknowledgement and retry safeguards remain in place.
- The linked phone refreshes while the app is in the foreground. Manual Sync gives a short result message; there is no permanent sync information bar above the shared home or parent dashboard.
- An in-flight sync whose pairing details change now completes its callback instead of leaving the UI waiting.

The data model remains schema 1. Transport remains unencrypted LAN HTTP; use a trusted home network.

## Verification

- Build and lint pass: zero errors, 19 maintenance warnings and six hints.
- 60 JVM tests cover the existing rules plus desired-state reports, duplicate delivery, approval locking, mission reveal, reward reservations, stable request/cancellation IDs and stale reward configuration.
- 13 Android instrumentation tests cover both setups, language switching, the shared profile picker, the correct family PIN on a linked phone, rejection of a different local PIN, background relocking, child actions on the linked phone and real HTTP sync with a response lost after commit.
- Screenshots use isolated test profiles. Both roles use the same profile-picker component and the same parent-dashboard component.
- Live two-phone Wi-Fi verification remains pending because the other physical phone is not connected. A successful emulator test does not establish the other phone's installed version or network state.

## Screenshots

| First phone | Linked phone |
|---|---|
| ![Profile picker on the first phone](shared-phones/41-primary-picker-en.png) | ![The same profile picker on the linked phone](shared-phones/44-linked-picker-en.png) |

| Parent PIN on linked phone | Parent dashboard after PIN |
|---|---|
| ![Gujarati parent PIN gate](shared-phones/45-linked-pin-gu.png) | ![Shared parent dashboard](shared-phones/46-linked-dashboard-gu.png) |

Download the [1.3.3 preview APK](https://github.com/dd-joshi/PoketStar/releases/download/v1.3.3/StarPocket-1.3.3.apk). Install over the existing application; no data reset is needed.
