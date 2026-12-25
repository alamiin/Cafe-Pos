# ANSWERS

All figures come from my own engine. To print them, run:

```
./gradlew :core:testDebugUnitTest --tests '*AnswersTest*' -i | grep -A12 ANSWER
```

The test is `core/src/test/java/com/alamiin345/cafepos/core/AnswersTest.kt`. The Q1 to Q3 totals are also asserted in `DaySummaryTest` (`TC-18`), which runs the six orders through the real Room DAO logic and the summary.

Money is in BDT. Times are server time (Asia/Dhaka).

## Q1. Payable per order, 20 November 2026

| Order | Time | Subtotal | Order discount | VAT | Payable |
|---|---|---|---|---|---|
| O1 | 08:40 | 330.00 | none | 16.50 | 347 |
| O2 | 15:10 | 834.00 (P1 120.00, P2 66.00) | none | 41.70 | 876 |
| O3 | 16:59 | 1,045.00 (P2 45.00) | C1 104.50 | 47.03 | 988 |
| O4 | 17:00 | 1,235.00 (P1 120.00) | T1 80.00 | 57.75 | 1,213 |
| O5 | 11:20 | 550.00 | C1 55.00 | 24.75 | 520 |
| O6 | 15:45 | 924.00 (P1 300.00, P2 36.00) | none | 46.20 | 970 |

**Day total: 4,914 BDT** (491,400 poisha).

## Q2. Cash and card totals

- **Cash: 2,325 BDT.** O1 347, O3 488 (payable 988 less card 500), O5 520, O6 970.
- **Card: 2,589 BDT.** O2 876, O3 500, O4 1,213.

Cash plus card is 4,914, which equals the day total.

## Q3. Top item by units

**Croissant, 9 units** (O1 1, O4 2, O6 6). The free bakery unit in O6 counts as sold. The next items are Brownie and Americano with 4 each.

## Q4. O3 step by step

O3 = Iced Tea Large x3, Chicken Sandwich x2, coupon DEVS10, at 16:59:00.

1. Unit prices. Iced Tea Large = 120 + 30 = 150.00. Chicken Sandwich = 320.00.
2. Line totals. 150.00 x 3 = 450.00. 320.00 x 2 = 640.00. Sum = 1,090.00.
3. P1 Bakery 3-for-2. There are no bakery units, so P1 = 0.
4. P2 Happy hour. 16:59:00 is inside 15:00 to 17:00. 10% of the beverage line, 450.00 x 10% = 45.00, which is exact, so no rounding.
5. Subtotal = 1,090.00 - 0 - 45.00 = **1,045.00**.
6. Order discount. T1 applies (1,045.00 >= 1,000.00) and is 80.00. C1 is 10% of 1,045.00 = 104.50, which is exact and under the 120.00 cap. The coupon is valid (before 1 December). 104.50 > 80.00, so **C1 wins**.
7. Discounted subtotal = 1,045.00 - 104.50 = **940.50**.
8. VAT 5% = 940.50 x 0.05 = 47.025. This is a tie, so half-up rounds to **47.03** (4,702.5 poisha becomes 4,703).
9. Before final rounding: 940.50 + 47.03 = 987.53.
10. Final payable, half-up to whole BDT: 987.53 becomes **988**.

## Q5. Card payment of 1,077 BDT, second by second

The BDT amount ends in 77, so the SDK approves the charge and drops the callback.

- **t = 0.0 s.** The cashier taps "Charge card". In one Room transaction the app saves the checkout (sale id, priced order, and a card attempt `<saleId>-C1` in state PENDING). The screen shows "Waiting for card".
- **t = 0.0 s.** `terminal.charge(107700, ref)` is called once. The SDK records `attempts(ref) = 1` and `status = APPROVED`. The money is taken. It never calls back.
- **t = 0 to 15 s.** The app waits. Other tenders are blocked and Cancel is disabled. Rotating the screen changes nothing, because the charge runs in the app scope. If the process were killed here, the next launch would find the pending ref in Room and call `queryStatus` instead of `charge`.
- **t = 15 s.** The timeout fires. The app calls `queryStatus(ref)`, which returns APPROVED. It does not call `charge` again.
- **t = 15 s.** `settleCard` runs in one transaction. It marks the card APPROVED, the payments now cover the payable, so it writes the sale (with its payments and receipt number) and clears the checkout. The cashier sees "Done". The upload to the server is queued.

**Charges at the terminal afterwards: 1.** `attempts(ref) == 1`. (Test TC-12.)

## Q6. One more Brownie on the TC-06 order

TC-06 order: Latte Large x2 (unit 410.00), Croissant x2, Brownie x3 (was x2), 20 Nov 15:30, DEVS10.

- Lines: 820.00 + 300.00 + 360.00 = 1,480.00.
- P1 = 120.00. P2 = 82.00. Subtotal = 1,480.00 - 120.00 - 82.00 = **1,278.00**.
- C1 = 10% of 1,278.00 = 127.80, capped at **120.00**. T1 is 80.00, so C1 wins.
- Discounted subtotal = 1,158.00. VAT = 57.90. Total = 1,215.90, so the payable is **1,216 BDT**.

**Why P1 did not change.** P1 frees `floor(bakeryUnits / 3)` of the cheapest bakery units. Before there were 4 bakery units (2 Croissant + 2 Brownie), and floor(4/3) = 1 free unit: the cheapest, a Brownie, 120.00. Now there are 5, and floor(5/3) = 1. The count of free units is still 1, and the cheapest unit is still a Brownie at 120.00. The second free unit would only arrive at 6 bakery units. The extra Brownie raises the line total by 120.00, but the discount stays the same. The coupon then hits its 120.00 cap, which is why the payable rises by 122 (1,094 to 1,216) and not by about 126.
