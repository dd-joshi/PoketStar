# StarPocket — Project Plan

| | |
|---|---|
| **Version** | 1.3 — clear task checkbox and completion feedback |
| **Date** | 2026-12-26 |
| **Status** | Implemented; engine and UI QC completed |
| **App** | StarPocket — `com.lab.gharboard` · project `StarPocket` |
| **Workspace** | `d:\Lab\TV app` |

## 1. What we are building

A private, **offline** points, rewards and savings app:

- **Kids phone** (shared; up to 4 kid profiles): today's tasks → tick → earn points → game-zone prize shop (50–250 🎫) → savings with weekly interest.
- **Papa phone** (master control): verify/correct each kid's day + Submit, approve perk requests (auto-deduct), manage tasks, weekdays, Mystery missions, shop, interest, pairing — all from Settings.
- Replaces the printed "MY POINTS CHART" + prize sheet: per-kid digital charts kept forever (no week-paper to preserve).
- **No internet, no accounts, no cloud.** The two phones sync only on home Wi-Fi (LAN).

**Goals:** good habits + basic financial awareness (earn → choose → spend or save → interest), **without pressure**.
**Non-goals:** TV app, AI chat, cloud, multi-family, real money, iOS.

## 2. Anti-pressure constitution

1. No red, no "failed", no deduction for missed tasks (missed = simply not earned).
2. No sibling comparison / leaderboards.
3. Balance never negative; spend only when affordable; pending requests hold points.
4. Same-day lock: Papa edits today only; past days read-only forever.
5. Silent correction: un-ticking a false report just reverts to ○ — no shaming label.
6. Pause day (રજા 🎉) freezes everything gracefully (exams, functions, sickness).
7. Habits graduate (21 days ≥ 80%) — leave the checklist, history kept.
8. ≥48dp touch targets; short bilingual text (Gujarati first); symbol + text labels (never colour-only).
9. Data stays on the two phones.

## 3. Roles & devices

| Device | Role | Notes |
|---|---|---|
| Kids phone | **Master data** + Kids UI | works fully offline all day; quiet LAN listener on home Wi-Fi |
| Papa phone | Mirror + outbox + Parent UI | edits/approvals queue → pushed on 🔄 Sync |

- First run: "આ ફોન કોના?" → બાળકોનો ફોન / પપ્પાનો ફોન.
- Kids phone has a PIN-locked Parent corner (single-phone fallback + pairing code).
- 🔄 Sync button exists only on Papa's phone.

## 4. Screens

### 4.1 Kids app

1. **Profile picker** — avatar cards (≤4) + 🔒 પપ્પા માટે (PIN).
2. **આજે · Today** — weekday-filtered tasks: `[ ] ○ બાકી` → tap → `[⏳] મોકલ્યું` → approved `[✓] +N⭐`. 🎁 Mystery block only when Papa set one (reveal card "🎁 કાર્ડ ખોલો!").
3. **📅 પોઈન્ટ ચાર્ટ** — digital MY POINTS CHART: tasks × Mon–Sun, ticks, `Weekly total N pts`, `🏦 રવિવારે વ્યાજ +K⭐`, ‹ › other weeks.
4. **🎁 ઇનામની દુકાન** — ticket wall 50–250 🎫; બચત / હોલ્ડ / ઉપલબ્ધ; affordable `[લો!]`, locked 🔒 `બાકી N⭐` + progress bar; my requests (પપ્પા પાસે ⏳ / મળી ગયું ✓ / રદ).
5. **🏦 બચત** — balance, next-Sunday interest preview, week history (કમાયા / વાપર્યા / વ્યાજ).
6. **PIN gate → Parent corner** (kids phone only).

Footer on all kids screens: `📅 આ અઠ. N pts · 🏦 બચત M⭐ · વ્યાજ +K⭐`
Bottom nav: `🗓️ આજે | 📅 ચાર્ટ | 🎁 દુકાન | 🏦 બચત`

### 4.2 Papa app

1. **Home (1st screen)** — profile cards (today progress `4/9 ✓ · ⏳ 2 · આજે મળ્યા 35⭐`), `➕ નવું profile (n/4)` slot (hidden at 4/4), 🔄 Sync + ⚙ Settings top-right, footer value bar. **No bottom tabs.**
2. **Profile screen (Papa mode)** — same layout as the kid's Today screen, plus:
   - toggle **today only**: `[⏳ આરવે]` kept → approve; un-tick → silent revert; `[ ]` ticked by Papa → credit;
   - `🎁 આજની Mystery … [✖]`;
   - `🛍️ માંગણી` — this kid's perk requests: `perk · 🎫 price · date` → `[મંજૂર ✓ — N⭐ કપાયા]` (instant: auto-deduct, dated) / `[રદ]`;
   - sticky `⬇ સબમિટ કરો (n)` with summary (`2 નવી મંજૂરી · 1 પાછું ખેંચ્યું`);
   - ⚙ → **Task Update**: tasks (✏️ name/emoji/pts · 🗄 archive · ➕ add); **weekday chips સો મં બુ ગુ શુ શ ર per task** (default all 7); **Mystery manual** (`➕ આજે માટે સેટ કરો`, recents chips, ✖).
3. **⚙ Settings (menu from Home)** — everything else lives here: 🔗 Kids ફોન પેર કરો · 🏦 વ્યાજ દર (5% default + preview) · 🎁 ઇનામની દુકાન (perks + 🎫) · 📅 હપ્તો (week review, interest preview, chart, graduation) · ✅ જાતે મંજૂર (2 switches) · 👶 Profiles (rename/emoji/colour, add ≤4) · ℹ️ વિશે.

Footer value bar on all Papa screens.

## 5. Economy rules (single source: `core/Engine.kt`)

### 5.1 Tasks

- **Daily task** per kid: `title, emoji, pts (0–99), weekday set (default all 7)`; Today shows only today's; **archive, never delete** (history intact).
- **Mystery (manual)**: Papa sets title/emoji/pts for a kid for **today only**; auto-expires tomorrow; ✖ cancels early; recents chips re-pick in one tap.
- States: `PENDING ○` → kid tick → `REPORTED ⏳` → approve → `APPROVED ✓` (+pts). Kid may un-tick REPORTED before approval.
- Points captured **at approval time** — editing pts never rewrites history.

### 5.2 Approvals

- Default: Papa verifies + Submit. Auto-approve switches (tasks / missions) = instant credit on kid tick.
- Submit (today only): kept-checked → APPROVED + credit; reported & unchecked → silent revert to PENDING; Papa-checked un-ticked → APPROVED + credit.
- Bonus +1..3⭐ "caught being good" (instant). Pause day: no Mystery, nothing counts, 🎉 everywhere.

### 5.3 Ledger · weekly total · savings · interest

- Every credit/debit = `LedgerEntry{date, ts, delta, note, kind}` — always date-stamped.
- Balance (savings) = Σ deltas; never negative.
- **Weekly total** = Σ positive deltas in current Mon–Sun week (running; resets Monday).
- **Interest**: each Sunday close, `floor(balance × rate%)` (default **5%**, editable 0–20) → entry `વ્યાજ +N⭐` dated that Sunday; computed lazily over missed weeks (deterministic from ledger dates); none if balance ≤ 0.
- Footer: 📅 આ અઠ. = week earned · 🏦 બચત = balance · વ્યાજ = total interest earned.

### 5.4 Prize shop & redemption

- Perk: title, emoji, 🎫 price (50–250), active on/off.
- Kid request: **no deduction**; amount **held**: `ઉપલબ્ધ = બચત − holds`; affordable `[લો!]`, else 🔒 + `બાકી N⭐` progress.
- Papa approves in that kid's profile: **auto-deduct** dated that day → `મળી ગયું ✓`; `રદ` releases hold; kid may cancel before approval.

## 6. Sync (LAN only — no internet)

- **Master:** kids phone holds `family_state.json`. **Papa phone** holds `parent_mirror.json` = last snapshot + **outbox** of Actions.
- **Transport:** UDP broadcast discovery on **:45872** (`GHARBOARD?` → `{port,name}`) + HTTP JSON `POST /sync` on TCP **:45871** (tries next 10 ports).
- **PAIR** `{pairCode}` — 6-digit code shown inside the kids phone's PIN-locked Parent corner → returns long-lived `token`.
- **SYNC** `{token, actions[]}` → kids phone applies actions (idempotent: `actionId`, last 100 kept) → returns fresh snapshot → Papa clears outbox.
- Discovery / pair / sync trigger **only from Papa's 🔄 Sync**; kids app shows zero sync UI.
- Kids phone runs a **quiet LAN listener** while on home Wi-Fi (foreground service + subtle notification; stops when not on Wi-Fi).
- Fallback: manual `IP:port` entry on Papa phone. Errors: `unreachable`, `needs_pair` (token forgotten → re-pair).
- After Submit / perk approve: auto-try sync; if unreachable show `Sync બાકી` chip.
- Scope: home LAN + token auth; no TLS (accepted for private home use).
- Permissions: `INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` (LAN only — airplane mode: kids app still fully works locally).

## 7. Data model (Gson JSON; every field has a default → forward compatible)

```
FamilyState { schema, kids[], tasks[], days{yyyy-MM-dd→DayRecord}, perks[], ledger[], redemptions[], settings, rev, recentActionIds[] }
Kid         { id, name, emoji, colorIndex }
Task        { id, kidId, title, emoji, stars, weekdays[7], active, createdAt, graduatedOn }
DayRecord   { date, paused, items{taskId→ItemState}, mission{kidId→Mission} }
ItemState   { status(PENDING|REPORTED|APPROVED), reportedAt, approvedAt, bonusStars, starsAwarded }
Mission     { title, emoji, stars, revealed, item }
Perk        { id, title, emoji, costStars, active }
Redemption  { id, perkId, perkTitle, perkEmoji, kidId, date, costStars, delivered, createdAt }
LedgerEntry { id, kidId, date, ts, delta, note, kind(TASK|MISSION|BONUS|PERK|REFUND|INTEREST) }
Settings    { pinHash, pinSalt, autoApproveTasks, autoApproveMissions, interestRate, syncToken, lastInterestWeek }
Action      { actionId, type, date, kidId, itemId, number, flag, text, payload… }
```

**Action types (parent → master):** `APPROVE_ITEM` · `REVERT_ITEM` · `GIVE_BONUS` · `APPROVE_REDEMPTION` · `CANCEL_REDEMPTION` · `UPSERT_TASK` · `ARCHIVE_TASK` · `SET_TASK_DAY` · `SET_MYSTERY` · `CLEAR_MYSTERY` · `UPSERT_PERK` · `SET_PERK_ACTIVE` · `PAUSE_DAY` · `UNPAUSE_DAY` · `SET_SETTINGS` · `UPSERT_KID` · `GRADUATE_TASK`.

**File safety:** write `*.tmp` → atomic rename; corrupt read → start empty (never crash).

## 8. Colour scheme (kid-friendly, warm, calm — all in `ui/theme/Color.kt`)

| Token | Hex | Use |
|---|---|---|
| bg | `#FFF9EF` | App background (warm cream) |
| surface | `#FFFFFF` | Cards, sheets |
| primary | `#12A594` | Buttons, selected tab, links |
| onPrimary | `#FFFFFF` | Text on primary |
| sun | `#FFC93C` | ⭐ stars, highlights, progress fill |
| coral | `#FF7A59` | Mystery reveal card, fun moments |
| success | `#2FA84F` | Approved ✓ |
| waiting | `#F2A33C` | Reported ⏳ (gentle amber, never red) |
| pending | `#98A2AE` | ○ pending, muted text |
| danger | `#E5484D` | **Admin only** (archive / cancel) — never on a kid task |
| parentBadge | `#3E4C9A` | Papa-mode header banner |
| kid0 | `#12A594` | Profile colour 1 (teal) |
| kid1 | `#F2793B` | Profile colour 2 (orange) |
| kid2 | `#7C5CD6` | Profile colour 3 (violet) |
| kid3 | `#E85D8D` | Profile colour 4 (pink) |

Rules: light theme only (v1); cards 16dp rounded; ≥48dp targets; status = symbol + text (`⏳ મોકલ્યું`), never colour alone; emojis as icons (no icon font needed).

## 9. Key mockups (final, agreed in chat)

### 9.1 Kid Today (with footer + nav)
```
┌────────────────────────────────────┐
│ ‹  🐯 આરવ              બચત ⭐ 130  │
│ આજે · સોમ 22 ડિસે                   │
│ આજનાં કામ                         │
│ [✓] Homework                  +5⭐ │
│ [⏳] Water plants              +5⭐ │
│ [ ] Clean room                +2⭐ │
│ 🎁 Mystery Mission                 │
│ ┌────────────────────────────────┐ │
│ │         🎁 કાર્ડ ખોલો!          │ │
│ └────────────────────────────────┘ │
├────────────────────────────────────┤
│ 📅 આ અઠ. 128 pts · 🏦 બચત 130⭐ · વ્યાજ +6⭐
├────────────────────────────────────┤
│ 🗓️ આજે  📅 ચાર્ટ  🎁 દુકાન  🏦 બચત │
└────────────────────────────────────┘
```

### 9.2 Papa profile screen (Papa mode) + pending perk request
```
┌────────────────────────────────────┐
│ ‹ 👨 પપ્પા મોડ · 🐯 આરવ       ⚙️   │
│ [✓] Homework +5⭐  [✓] Reading +7⭐  │
│ [⏳ આરવે] Water plants +5⭐         │
│ [ ] No fighting +5⭐                │
│ 🎁 આજની Mystery: 🌱 પાણી +10⭐  [✖] │
│ 🛍️ માંગણી: 🍫 Chocolate 🎫50 · 22 ડિસે│
│  [મંજૂર ✓ — 50⭐ કપાયા]        [રદ]  │
│ 2 નવી મંજૂરી · 1 પાછું ખેંચ્યું     │
│ ┌────────────────────────────────┐ │
│ │      ⬇ સબમિટ કરો (3)           │ │
│ └────────────────────────────────┘ │
├────────────────────────────────────┤
│ 📅 આ અઠ. 128 pts · 🏦 બચત 130⭐ · વ્યાજ +6⭐
└────────────────────────────────────┘
```

### 9.3 Task Update (⚙ from profile) — weekday chips + manual Mystery
```
│ Homework            5⭐   ✏️ 🗄 │
│  [સો✓][મં✓][બુ✓][ગુ✓][શુ✓][શ✓][ર✓] │
│ Water plants        5⭐   ✏️ 🗄 │
│  [સો✓][મં·][બુ✓][ગુ·][શુ✓][શ·][ર·] │
│ 🎁 Mystery (manual, આજે માટે)      │
│  [➕ આજે માટે સેટ કરો]              │
│  પાછલાં: [🌱 પાણી] [🍳 મદદ] [🧺 કપડાં]│
```

### 9.4 Settings menu (all management from Home ⚙)
```
│ 🔗 Kids ફોન પેર કરો            › │
│ 🏦 વ્યાજ દર (રવિવારે 5%)        › │
│ 🎁 ઇનામની દુકાન (50–250 🎫)     › │
│ 📅 હપ્તો / ચાર્ટ + interest preview › │
│ ✅ જાતે મંજૂર (કામ / Mission)     › │
│ 👶 Profiles (નામ / emoji)      › │
│ ℹ️ વિશે — ઘર બોર્ડ 1.0            › │
```

## 10. Architecture & module layout (modular, change-friendly)

```
app/src/main/java/com/lab/gharboard/
├── core/      Models.kt · Engine.kt · Dates.kt · Pins.kt · Json.kt    (pure Kotlin, no Android)
├── sync/      SyncProtocol.kt · SyncServer.kt · SyncClient.kt
├── data/      AppPrefs.kt · KidsRepo.kt · ParentRepo.kt · SyncHost.kt
├── service/   LanListenerService.kt
├── ui/        theme/ (Theme, Color, Type) · common/ · kids/ · parent/
├── MainActivity.kt
└── GharBoardApp.kt
app/src/test/java/com/lab/gharboard/  EngineTest.kt · SyncTest.kt
```

- Layering: `ui → data → core`; sync only moves Actions + snapshots; **UI never computes points** — only `Engine`.
- Small files (<300 lines) so things stay easy to change.
- Change map:

| Want to change | Touch only |
|---|---|
| Colours / look | `ui/theme/Color.kt`, `Theme.kt` |
| Any wording | the owning screen file (bilingual strings) |
| Interest formula / default % | `Engine.kt` interest fn + `Settings.interestRate` default |
| New rule / task type | new `Action` type + `Engine` branch + UI button |
| Sync ports / protocol | `SyncProtocol.kt` (+ Server/Client) |
| App name | `res/values/strings.xml` (`app_name`) |

## 11. Tech stack & build

Kotlin 2.0.21 · Jetpack Compose Material3 · single `:app` module · Gson JSON file store (atomic writes, no Room) · minSdk 26 / target+compile 35 · AGP 8.13.2 · Gradle 8.13 · JDK 21 (Android Studio JBR via `org.gradle.java.home`) — same versions cached on this machine as the IO-Switch project.
Build: `.\gradlew.bat assembleDebug testDebugUnitTest` · SDK `C:\Android` · emulator AVD `Pixel_8`.

## 12. Testing & validation

- **JVM unit tests:** state transitions (tick→report→approve); submit (approve / silent revert / Papa-credit); auto-approve; bonus; ledger sums; weekly total (Mon–Sun); interest multi-week + rounding; perks hold / approve auto-deduct / cancel release; never negative; pause day; weekday filtering; mystery one-day expiry; graduation; idempotent action replay; sync (PAIR bad/good code, token auth, outbox applied once, dedupe — loopback 127.0.0.1); PIN hash.
- **Manual:** `assembleDebug` → install on `Pixel_8` emulator → walk kids flow + PIN corner + parent flow → screenshots reviewed.
- **Real phones:** sideload on kids phone (Family Link allow / adb), install on Papa phone → pair with code → use a real week.

## 13. Milestones

| # | Deliverable |
|---|---|
| M0 | Scaffold: gradle files, manifest, res, icon — ✅ exists (no Kotlin yet) |
| M1 | `core/` Engine + Models + Dates + Pins + unit tests |
| M2 | `data/` repos + app shell + role/setup + PIN gate |
| M3 | Kids screens (picker, today, chart, shop, savings) |
| M4 | Parent screens (home, profile day, task update, settings + sub-screens) |
| M5 | Sync (service, pair, sync, outbox) + tests |
| M6 | Full validation: tests, emulator, screenshots, README |

## 14. Risks & mitigations

| Risk | Mitigation |
|---|---|
| Router blocks phone↔phone (AP isolation) | manual IP entry; hotspot fallback |
| Android background limits | foreground service w/ subtle notification; stoppable |
| Family Link blocks sideload | allow via parent PIN / install over USB adb; steps documented |
| Emoji/font differences | text labels always present; system Noto Gujarati |
| Data loss | tmp-file + atomic rename; corrupt read → safe empty |
| Clock/date jumps | ledger rows dated at event time; interest derived from ledger dates |
| Scope creep | this plan is the contract — new ideas go to a v2 list |

## 15. Workspace state at freeze

- **Exists:** Gradle wrapper, root/app build scripts, `gradle.properties`, `local.properties`, `libs.versions.toml`, `AndroidManifest.xml`, `res/values/*`, adaptive launcher icon.
- **No Kotlin source yet** — build starts at M1.
- Empty legacy folders from the abandoned "Hello TV" idea remain (harmless; clean later with user OK).
- **Next:** build M1 → M6 exactly to this plan.
