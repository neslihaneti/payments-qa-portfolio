# Prompt template: split-payment merge tests (pytest) · v1

Variables: {error_code} {rule} {scenario}

You are writing a pytest test for the merge stage of a split payment. The framework has four layers; use only them:
1. `framework/builders.py`: `mt_leg`, `mx_leg`, `api_leg` (never write message text by hand)
2. `framework/channels.py`: `channel_for(bank_number, base_url).send_leg(uetr, bic, amount, currency)`
3. `framework/checks.py`: `merge_record(db, uetr)`, `channels_used(db, uetr)` (check the database, not only HTTP)
4. `tests/`: the test cases

Write one test for {error_code}: {rule}. Scenario: {scenario}.
Rules (the test is rejected if any rule is broken):
1. Use the `start_service` and `sample` fixtures; use only validated test data from `samples/`.
2. Use `Decimal` for every amount, never float.
3. Check the HTTP status, validate the answer with `schemas/merge_response.schema.json`, and check the error code
   in the answer AND in the database.
4. No sleeps, no hard-coded ports.

Every generated test is reviewed by a person and run before it is added to the suite.
