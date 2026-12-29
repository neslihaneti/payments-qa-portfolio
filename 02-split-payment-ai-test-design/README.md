# 02 · Split payment: merge-stage error codes + AI test design (pytest)

> A practice project with an invented service, banks, error codes and data. The two files in `samples/` are examples in
> the format the prompt template asks for. They are not copies of real model outputs.

## The idea

One transfer is split across several banks. Each bank's part (a "leg") comes back through one of three channels: **FIN**
(MT messages), **SNF** (MX messages) or the **API**. When all the legs are in, the service merges them. The tests check
what happens when the total is short, one leg is too large, or a leg is missing.

The project also shows a careful way to use AI for test design. Prompt templates ask for test data and test cases.
Generated data often looks right and is still wrong, for example an IBAN with bad check digits or shares that don't add
up. So scripts check every record before a test uses it, and a person reviews the generated tests.

## Run it

```bash
pip install -r requirements.txt
pytest              # the mock service is started by the tests; no AI service is needed
```

## The framework: four layers

```
framework/builders.py   layer 1  build one leg: mt_leg (MT, FIN) · mx_leg (pacs.008, SNF) · api_leg (JSON, API)
framework/channels.py   layer 2  one adapter per channel, paired one to one with a builder; sent with requests
framework/checks.py     layer 3  read the result from the database: merge_record, channels_used
tests/                  layer 4  the test cases
```

A test only talks to the layers below it. If a channel changes, one adapter changes, not every test.

## What is inside

| File | What it is |
|---|---|
| `service/split_service.py` | mock service: open a split, receive legs on `/fin`, `/snf`, `/v1/legs`, merge; SQLite; `buggy` flag |
| `service/validators.py` | business rules for test data: IBAN mod-97, 2–20 banks, valid and unique BICs, shares = principal |
| `schemas/test_data.schema.json` | jsonschema for the shape of AI-generated test data |
| `schemas/merge_response.schema.json` | jsonschema for the merge answer |
| `prompts/split_payment_test_data.v1.md` | versioned prompt template for test data |
| `prompts/split_payment_test_cases.v1.md` | versioned prompt template for test cases (reviewed by a person) |
| `prompts/split_payment_merge_tests.v1.md` | versioned prompt template for the pytest merge tests |
| `samples/test_data_raw_with_mistakes.json` | a raw output with typical mistakes |
| `samples/test_data_validated.json` | the corrected output that passed validation |
| `tests/test_merge_error_codes.py` | the merge stage: MERGED through three channels, SP101, SP102, SP103 |
| `tests/test_generated_data.py` | jsonschema + validators on the generated test data |
| `tests/test_split_api.py` | opening a split: pytest + requests + jsonschema |

| Merge situation | Expected |
|---|---|
| every leg arrived, total = principal | 200 MERGED |
| legs add up to less than the principal | 422 SP101 |
| one bank's leg is more than its share | 422 SP102 |
| a bank's leg has not arrived | 422 SP103 |

## Bug vs. Fix

**1. Merge (the service):**
- **Bug:** the buggy merge compares rounded, whole amounts. Legs that add up to 24,999,999.96 round to 25,000,000, so
  a payment 4 cents short is MERGED.
- **Caught by:** `test_short_total_is_rejected_with_SP101`. It runs against the fixed and the buggy service; the buggy
  run is marked `xfail(strict=True)`, so the build stays green while the bug and its detection stay visible.
- **Fix:** compare exact decimals (`Decimal`), never rounded or float amounts.

**2. AI-generated test data:**
- **Bug:** a generated record has one IBAN with wrong check digits and shares that add up to 24,999,999.96.
- **Caught by:** jsonschema checks the shape (it passes: the shape is right), then `validators.problems()` checks the
  rules (it fails, with reasons). A share with three decimals is already stopped by the schema.
- **Fix:** regenerate or correct the record until it passes both; only validated data is used by the tests.

Real output of `pytest`:

```text
[raw output] rejected:
  - bank BNKDBE2X IBAN BE00771908830000302584 fails mod-97
  - shares add up to 24999999.96, principal is 25000000.00
[validated output] 12 banks, problems: []
[schema] rejected: '2083333.333' does not match '^\\d+\\.\\d{2}$'
[merge] 200 MERGED, total 25000000.00, legs came through ['API', 'FIN', 'SNF']
[fixed merge] 422 {... 'code': 'SP101', 'message': 'legs total 24999999.96 is short of 25000000.00 by 0.04'}
[buggy merge] 200 {... 'status': 'MERGED', 'total': '24999999.96'}
[merge] 422 SP103: leg not received from BNKEES2X
[merge] 422 SP102: leg from BNKCNL2X is over its share by 1000.00
[api] 201, 12 legs, legs add up to 25000000.00 EUR
[api] 422 SPLIT_INVALID
11 passed, 1 xfailed
```

## How the templates are used with Claude Code / Copilot

Fill the variables of a template, give it to the assistant, save the output (JSON test data or a pytest test), check
it (`pytest tests/test_generated_data.py` for data; review and run for tests), and only then add it. The tests never
call an AI service, so they are fast and repeatable.
