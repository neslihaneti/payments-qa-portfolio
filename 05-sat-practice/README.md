# 05 · SAT practice platform

> A practice project with invented questions, students and rules.

## The idea

Students sign in, take a short practice exam and see their score. The same score must be right in three places: on the
screen, in the API answer and in the database. The tests cover all three, and a JMeter plan adds load.

## Run it

```bash
mvn test                 # API + SQL, Selenium data-driven UI, Cucumber BDD (Java 17+, Maven, Chrome)
./load/step_load.sh      # JMeter step load 10 -> 50 -> 100 students (needs `jmeter` on PATH)
```

## What is inside

| File | What it is |
|---|---|
| `src/main/java/sat/SatApp.java` | the platform: login, 6-question practice exam, score page, `/api/exam/start`, `/api/exam/submit`, H2 SQL database |
| `src/test/java/sat/api/ExamApiSqlTest.java` | REST Assured submits an exam; a SQL query checks the stored result equals the API's |
| `sql/data_quality_checks.sql` | data-quality rules on `exam_results`, run by hand; each query returns the rows that break a rule, so empty = pass |
| `src/test/java/sat/ui/*Page.java` | page objects (Page Object Model) with explicit waits |
| `src/test/java/sat/ui/ExamUiTest.java` | one UI test method, one TestNG `@DataProvider` row per student |
| `src/test/resources/features/practice_exam.feature` + `bdd/` | Cucumber BDD scenarios (Gherkin) and step definitions, run through TestNG |
| `load/exam_load.jmx`, `load/step_load.sh` | JMeter plan (start + submit, score assertion) and the step-load runner with pass criteria |

## Bug vs. Fix

- **Bug:** the API returns the exact score (4 of 6 → **66.67**), but the buggy build writes it to the database through an
  `int` cast, so the stored score is **66.00**. The student would see a different score on the progress report.
- **Caught by:** REST Assured reads the API score, then a SQL query on `exam_results` reads the stored score; they must
  be equal.
- **Also caught by:** rule 1 in `sql/data_quality_checks.sql` (stored score ≠ correct / total), without looking at
  the API at all.
- **Fix:** store the exact `BigDecimal` in a `DECIMAL(5,2)` column.

## A failure that was not a product bug

The UI test passed for two students and failed for the third, `cem`. The clicks did nothing. The button was visible, and
waiting longer didn't help, so I changed one thing at a time:

| Login | Chrome password-leak check | Exams submitted |
|---|---|---|
| `alice` | on (default) | 6 of 6 |
| `bob` | on (default) | 6 of 6 |
| `cem` | on (default) | 0 of 6 |
| `cem` | off | 10 of 10 |

Chrome checks sign-in details against known password leaks. The practice login `cem` / `pass` appears to be on that list.
The warning isn't visible in headless mode, but it blocks the page. `Browser.java` now turns that check off for the tests.

## Real output

```text
[api+sql buggy] API score 66.67, DB score 66.00 -> mismatch caught
[api+sql fixed] API score 66.67, DB score 66.67
[ui] alice: 6 / 6 correct, Score: 100.00%
[ui] bob: 4 / 6 correct, Score: 66.67%
[ui] cem: 1 / 6 correct, Score: 16.67%
[bdd] 6 / 6 correct, Score: 100.00%
[bdd] 3 / 6 correct, Score: 50.00%
3 Scenarios (3 passed) · Tests run: 8, Failures: 0

--- 100 users, 5 s ramp-up, 10 exams each
              request  samples  avg ms   p90   p95    p99  max  error %  req/s
 POST /api/exam/start     1000     0.4   1.0   1.0    1.0   11      0.0  202.8
POST /api/exam/submit     1000     0.4   1.0   1.0    1.0    3      0.0  202.8
CHECK 100 users: errors 0/2000, p95 1.0 ms (limit 500) -> PASS
```

(10 users: 0/200 errors, p95 3.0 ms; 50 users: 0/1000 errors, p95 1.0 ms. Local machine; the numbers show the method,
not production capacity.)

Data-quality rules (`sql/data_quality_checks.sql`) after three submitted exams (alice 4/6, bob 6/6, cem 1/6):

```text
== buggy build
rule 1: 2 row(s) (FAIL)
   exam_id=1  student=alice  correct=4  total=6  score=66.00
   exam_id=3  student=cem  correct=1  total=6  score=16.00
rule 2: 0 rows (pass)
rule 3: 0 rows (pass)
rule 4: 0 rows (pass)
== fixed build
rule 1: 0 rows (pass)
rule 2: 0 rows (pass)
rule 3: 0 rows (pass)
rule 4: 0 rows (pass)
```
