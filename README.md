# Cafe POS

An offline-first point-of-sale app for a cafe. It prices orders with a pure-Kotlin engine, takes cash, card and split payments, saves every sale to Room, and uploads sales in the background to a fake in-app server.

Design choices are in [DECISIONS.md](DECISIONS.md). Worked numbers for the acceptance orders are in [ANSWERS.md](ANSWERS.md).

## Setup

Requirements:

- Android Studio with the Android SDK 37 installed (`compileSdk` and `targetSdk` are 37, `minSdk` is 24).
- JDK 25. `gradle/gradle-daemon-jvm.properties` asks for toolchain 25, and the Foojay resolver downloads it if it is missing.

Commands (from the repository root):

```
./gradlew test                      # all unit tests, core and app
./gradlew :core:test                # pricing and validation only
./gradlew assembleDebug             # debug APK in app/build/outputs/apk/debug/
./gradlew installDebug              # install on a connected device or emulator
```

To print the numbers quoted in ANSWERS.md:

```
./gradlew :core:testDebugUnitTest --tests '*AnswersTest*' -i | grep -A12 ANSWER
```

Debug builds have a **Tests** tab with controls for the fake server: go offline, force upload failures, close the app right after the server saves an order, and so on. The tab is not shown in release builds.

CI is `.github/workflows/test.yml`. It runs `./gradlew test` on every push.

## Architecture

Two Gradle modules, MVVM, Hilt for dependency injection.

```
:core   pricing, validation, money, time, catalogue model (no UI, no Room, no Hilt)
:app    data layer, fake server, ViewModels, Compose UI
```

**`:core`** holds the rules. `validate(selection, product, catalog)` returns every violation. `priceOrder(lines, catalog, coupon, serverTime)` is a pure function that works in Long poisha. The catalogue, rules and promotions are data (`Catalog.kt`), so the engine has no product IDs or prices in it. The module is an Android library, because it uses core library desugaring for `java.time` on API 24. It has no Android code, and its tests run on the plain JVM.

**`:app`** has these parts:

| Package | Contents |
|---|---|
| `data` | Room database (`PosDatabase`), `Payments` (checkout state machine), `Uploader` and `UploadQueue` (WorkManager), `TrustedClock` and `ServerTime`, `CardTerminal` wrapper, `summarise` for the day summary |
| `server` | `CafeApi` interface and `FakeCafeServer`, an in-memory fake with latency, random failures, its own clock and idempotent order saving |
| `di` | `AppModule`, the single Hilt module |
| `ui` | `sell`, `payment`, `sales` and `tests` screens, plus shared Compose components |
| `com.devsstream.terminal` | `LegacyCardTerminal.java`, copied unchanged |

How a sale flows:

1. `SellViewModel` prices the cart with the engine, using `TrustedClock` for the time. The cart is saved in Room, so it survives a restart.
2. `Payments.chargeCard` reserves a card attempt in the `checkout` table, then calls the terminal through `LegacyCardTerminalClient`. It runs in an app-wide scope, so rotating the screen does not cancel it.
3. When the payments cover the payable, `SaleDao` writes the `sale` row in one transaction. It assigns the receipt number `T1-yyyyMMdd-NNNN` from the server date, and clears the cart and checkout.
4. `UploadQueue` watches for waiting sales and enqueues a WorkManager job (network constraint, exponential backoff). `Uploader` posts them oldest first. After 5 failed attempts a sale becomes FAILED and shows a Retry button.
5. The Orders and Summary screens read from Room as Flows, so they update as soon as a sale is saved.

Time: the phone's clock is never used for business logic. `TrustedClock` keeps the last server time plus the monotonic `elapsedRealtime` counter and the boot count, saved in SharedPreferences (see D1 and C4 in DECISIONS.md).

## Trade-offs

- **JSON columns instead of separate tables.** A sale stores its priced order and payments as JSON in one row. A single insert is atomic and a sale is self-contained, so later catalogue changes cannot change old receipts. The cost is that SQL cannot sum inside lines. The day summary loads one day's sales and sums them in Kotlin.
- **Card first, cash last.** This removes the case where cash is taken and the card is then declined. The cost is that the cashier cannot take cash first.
- **Unknown card result goes to the cashier.** If the terminal says NOT_FOUND, the app cannot tell "never charged" from "charged and forgotten", so it asks the cashier and never retries on its own. This is slower but can never charge twice.
- **Business logic runs on an app-wide scope.** Card charges and settlement survive rotation. The cost is that these coroutines are not tied to a screen, so tests need their own scopes.
- **Hand-written fakes in tests** instead of MockK or Mockito. Fakes for the DAO, terminal, clock and server are in `app/src/test/.../Fakes.kt`. They are easy to read, but the DAO fake re-implements some Room logic, so it can drift from the real DAO.
- **Room auto-migrations** (schema versions 1 to 4) keep upgrades simple, but they only cover additive changes.
- **The fake server persists in SharedPreferences,** so its orders and clock survive an app restart, as the brief's scenarios need.

## What is unfinished

Each item below is missing or incomplete against the brief.

- **No catalogue from the server.** The app has no `getCatalog()` call. The catalogue is a bundled value in `core/DemoCatalog.kt`. The fake server has no catalogue version and no "bump to version 2" test hook, so D5 (catalogue change while orders are unsynced) is only covered by the stored priced order and a unit test with a replaced catalogue. It is not testable end to end.
- **No `duplicate` flag.** `CafeApi.postOrder` returns only the server order number. The server does return the same number for a repeated sale id, but the app never sees `duplicate = true`.
- **No separate HTTP 500 after save at the API level.** The fake server throws an `IOException("HTTP 500")` for the 10% case. It does not model status codes or a response type.
- **Appendix B is not loaded as seed data in the app.** The six 20 November orders exist in `DaySummaryTest` (TC-18), which checks the summary. A fresh install does not contain them.
- **The Summary screen does not show the unsynced count.** The Orders screen shows "N not synced". The brief asks for it in the sales summary.
- **The card terminal forgets after a real process death.** This comes from the supplied SDK, which keeps its status in memory. The app handles it by asking the cashier, but I could not test it on a real terminal.
- **Bonus items.** The CI workflow is done. The live order board (fake WebSocket) is not built. `:core` has no Android runtime dependency, but it is still an Android library module, not a plain Kotlin or Multiplatform module.
- **Instrumented tests.** Only the default example test exists. All the checks are JVM unit tests.
- **No hand-run of every acceptance case on a device in this write-up.** The unit tests cover TC-01 to TC-18. I have not recorded a screen capture.

## Hours spent

About 12 hours in total.
