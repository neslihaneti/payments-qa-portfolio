# 01 · Case Management API error codes (Karate)

> A practice project with invented names, rules and data.

## The idea

A bank opens a case when a payment has to be stopped or recalled. If the request is wrong, the API must answer with the
documented status and error code. There is one Karate row per wrong input. The checks take seconds, so they can run
before every push.

## Run it

```bash
mvn test            # Java 17+, Maven; the mock API is started by the test itself
```

## What is inside

| File | What it is |
|---|---|
| `src/test/java/casemgmt/api/CaseApi.java` | the mock Case Management API (JDK HTTP server), `buggy` or fixed |
| `src/test/java/casemgmt/karate/error-codes.feature` | the Karate checks: one Scenario Outline row per wrong input |
| `src/test/java/casemgmt/karate/ErrorCodesTest.java` | runs the same feature against the fixed API and against the buggy API |
| `scripts/pre-push.sh` | the "run it before you push" hook |

| Wrong input | Expected |
|---|---|
| missing UETR | 400 CM001 |
| UETR is not a UUID v4 | 400 CM002 |
| invalid sender / receiver BIC | 422 CM003 |
| unsupported case type | 422 CM006 |
| unknown payment | 404 CM004 |
| second case for the same payment | 409 CM005 |

## Bug vs. Fix

- **Bug:** the buggy API uses the BICs before validating them. A short sender BIC crashes the handler and returns
  **500** instead of **422 CM003**; an invalid receiver BIC slips through to a later check and returns **409**.
- **Caught by:** the two invalid-BIC rows of the Scenario Outline.
- **Fix:** validate both BICs first and return 422 CM003.

Real output of `mvn test`:

```text
FIXED API: 8 passed, 0 failed
BUGGY API: 6 passed, 2 failed
status code was: 500, expected: 422 …
Tests run: 2, Failures: 0, Errors: 0
```

The second JUnit test *expects* the buggy API to fail exactly those two scenarios, so the build stays green while the
bug and its detection stay visible.
