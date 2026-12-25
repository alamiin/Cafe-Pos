## Checkpoints

### C1. Why not a Double, and how 47.025 is rounded

A Double stores a binary fraction, and most decimal amounts have no exact binary form. 1,094.31 is held as 1094.309999999999945430317893..., and 47.025 as 47.02499999999999857891452848.... Small errors like this add up over many operations. They also break comparisons such as `0.1 + 0.2 == 0.3`. Worst of all, they break "round half up". The number 47.025 is exactly on the half-poisha boundary, but as a Double it sits just below it. `round(47.025, 2)` gives 47.02 when the rule says 47.03.

By hand, using Long poisha:

- Discounted subtotal for O3 = 940.50 BDT = 94,050 poisha.
- VAT = 94,050 x 500 / 10,000 = 4,702.5 poisha. That is a tie.
- Half-up means add half the divisor, then integer-divide: (94,050 x 500 + 5,000) / 10,000 = 47,030,000 / 10,000 = 4,703 poisha = 47.03 BDT.

`Money.percent` does exactly this with Long arithmetic and `Math.multiplyExact`, so an overflow fails loudly instead of wrapping.

### C2. Card wrapper: when the callback comes

The wrapper is `LegacyCardTerminalClient.charge` in `CardTerminal.kt`. It creates a `CompletableDeferred`, calls `sdk.charge` once, then waits up to 15 seconds with `withTimeoutOrNull`.

- **(a) Once:** the callback completes the deferred on the SDK's thread. `await()` resumes and the wrapper returns Approved or Declined.
- **(b) Twice:** the second `complete()` is a no-op, because a `CompletableDeferred` takes only the first value. There is also a second guard. `settleCard` only acts when the card is still the unsettled one (`checkout.unsettled?.ref == ref`). Even a late second result could not create a second payment.
- **(c) Never:** after 15 seconds the wrapper calls `queryStatus(ref)`. It never calls `charge` again. APPROVED and DECLINED are returned as they are. NOT_FOUND becomes UNKNOWN, and the cashier decides (see C3 and Q5).
- **(d) After the coroutine was cancelled:** the callback only completes a deferred that nobody awaits, which is harmless. The charge itself lives in the app-wide scope, not the screen's. `Payments.chargeCard` runs inside `scope.async`, so rotating the screen or leaving it does not cancel the charge or its settlement. The cancelled screen just stops observing. If the process is killed, the next launch asks `queryStatus` (see C3 and D3).

Limitation: the supplied SDK keeps its status map in memory. After a real process death a fresh `LegacyCardTerminal` answers NOT_FOUND even for a charge that was approved. That is why NOT_FOUND maps to UNKNOWN, which needs the cashier's decision, and never to "not charged".

### C3. POST reached the server, app killed before reading the response

1. The sale is already in Room with `upload = WAITING`. The upload only changes that after the response arrives, so nothing was lost.
2. On the next launch `UploadQueue.followSales` sees a WAITING sale and enqueues the WorkManager job. WorkManager also keeps its own queued work across process death.
3. `Uploader.uploadAll` takes the oldest WAITING sale (`ORDER BY rowid`) and posts it again with the same sale id.
4. The fake server finds that id in its saved orders and returns the existing `S-xxxxxx` number without creating a new order.
5. The app marks the sale SYNCED with that number. The server still has exactly one order (test TC-15).

Gap: the brief says the server returns a `duplicate = true` flag. In my code `postOrder` returns only the order number, and the duplicate path is not surfaced to the app.

### C4. Phone clock says 19 November and the app is offline

The sale belongs to 20 November. `TrustedClock` stores an anchor (server time, plus the phone's `elapsedRealtime` at that moment and the boot count) in SharedPreferences. The current time is the server time at the anchor plus the time elapsed since. `elapsedRealtime` is a monotonic counter and does not move when the cashier changes the date. `Sale.businessDate` is the Dhaka date of that instant, never `System.currentTimeMillis`. Test TC-09 covers this.

If the phone rebooted since the last anchor, the elapsed counter restarted. The clock then adds the time since boot to the last known server time, which can only be late, and marks the status ESTIMATED. Sales made then carry `timeEstimated = true` and show as such. If the app has never reached the server, `instant()` throws. It does not fall back to the phone's clock.

## Decision points

### D1. Server time, offline and after restart

I keep one anchor: server time, `elapsedRealtime`, and the boot count, saved to SharedPreferences. `ServerTime.keepFresh` refreshes it every 60 seconds, with a 1 to 30 second backoff on failure. The anchor takes half the round trip into account. The clock then counts forward from it using the monotonic counter, so it works offline and survives an app restart. After a phone reboot it is marked ESTIMATED until the server answers again. I chose this over "ask the server for every sale" because the app must sell offline.

### D2. Order states and what the cashier sees

There are two stages.

- **Checkout** (before paid). Each card attempt is PENDING, APPROVED, DECLINED, UNKNOWN or NOT_CHARGED. PENDING shows "waiting for card". UNKNOWN shows "check again" and "Charged / Not charged" buttons for the cashier. DECLINED shows the reason and the remaining tenders. A checkout with an unsettled card cannot be cancelled.
- **Sale** (paid). WAITING is shown as "Waiting". SYNCED is "Synced" with the server number. FAILED shows the error and a Retry button. WAITING goes to FAILED after 5 failed tries, and Retry resets it to WAITING. A sale is never deleted, and a FAILED sale does not hold up later ones.

### D3. When the client id and card ref are created and stored

`reserveCard` runs in one Room transaction before the terminal is called. It creates the sale id (a UUID) the first time, and a card ref `<saleId>-C<n>` for each attempt, and saves both in the `checkout` table. Only then does `terminal.charge` run. If the process dies at any point, the ref is already on disk, so the next launch can call `queryStatus` instead of `charge`. A new attempt after a decline gets a new ref (`-C2`), so a declined ref is never reused. The sale row is written only when the payments cover the payable, and it reuses the same sale id, so the id the server sees was fixed before any money moved.

Small window: the process can die after the checkout row is saved but before `charge()` is called. The terminal then answers NOT_FOUND, which becomes UNKNOWN, and the cashier decides. This is safe (no double charge) but needs a human.

### D4. Split payment order, and a decline after cash

Card goes first, and cash comes last. The cash button says "Cash comes last. To split the payment, charge the card first". Cash is never recorded alone: `payCash` takes the remaining amount and completes the sale in the same transaction. So "declined after the cashier took cash" cannot happen in the app. The cashier takes cash only after the card has been approved. A decline leaves the checkout open and unpaid. The cashier can retry with the card (new ref), pay the rest in cash, or cancel. Cancel is allowed only when nothing was approved or is waiting.

### D5. Catalog changes while orders are unsynced

The sale stores the full priced order, with every line, unit price, discount and the `catalogVersion`, as JSON. The upload and the receipt both read that stored copy. So the prices sent and printed are the prices the customer paid, and a later catalog change cannot alter an old order.

Gap: this is only half done. The app has no `getCatalog()` call. The catalog is a bundled `val catalog` in `core/DemoCatalog.kt`, and the fake server has no version bump hook. The engine is data-driven and has a test with a replaced catalog, but the UI cannot yet load a new one from the server without a code change.

### D6. Room schema and JSON shapes

Three tables (database version 4, with exported schemas in `app/schemas`):

- `current_order`: one row (id 1) holding the cart as JSON (`lines`) and the coupon text.
- `checkout`: one row (id 1) holding `saleId`, the priced order as JSON, and the card attempts as JSON (`ref`, amount, state, auth code, reason).
- `sale`: primary key `id` (the client id), with a unique index on `receiptNo` and an index on `businessDate`. It holds `paidAt`, the priced order as JSON, the payments as JSON, `timeEstimated`, `upload`, `attempts`, `uploadError` and `serverOrderNo`.

Order, lines and payments are stored as JSON columns in one row, not as separate tables. That makes the "one transaction" requirement trivial and keeps a sale self-contained. The cost is that SQL cannot query inside lines, so the day summary does its sums in Kotlin after loading the day's sales. I chose that because a day has hundreds of sales, not millions. Money is Long poisha everywhere. Instants are epoch millis in Room and ISO text in JSON.
