"""
Explore https://www.saucedemo.com.

Cover the login flow with these scenarios:
- standard_user (successful login)
- locked_out_user (shows locked error)
- Empty username submission
- Empty password submission
- Invalid credentials

All passwords are: secret_sauce

Save the plan to specs/saucedemo-login.md
"""
# Test Plan: SauceDemo Login

**Target:** https://www.saucedemo.com
**Seed:** tests/seed.spec.ts
**Date:** 2026-08-20

## Overview
Validate the SauceDemo login form for a valid standard user, a locked-out user, missing credentials, and invalid credentials. Each scenario starts from the login page and verifies the resulting navigation or the exact user-facing error message.

## Preconditions
- The SauceDemo login page is reachable at `https://www.saucedemo.com`.
- A fresh browser context is used for each scenario.
- The login form exposes accessible `Username` and `Password` fields and a `Login` button.
- The password for all supplied users is `secret_sauce`.

## Scenarios

### Scenario 1.1 — Standard user logs in successfully
- **Priority:** P0
- **Tags:** @smoke | @critical
- **Preconditions:** The login page is displayed and no credentials are prefilled.
- **Steps:**
  1. Fill the `Username` field with `standard_user` — expected: the username value is accepted.
  2. Fill the `Password` field with `secret_sauce` — expected: the password is masked and accepted.
  3. Activate the `Login` button — expected: the user is navigated to the inventory page.
- **Assertions:**
  - The URL is `https://www.saucedemo.com/inventory.html`.
  - The `Products` heading is visible.
- **Edge cases considered:** Credentials must be entered in the intended fields; a successful login must not remain on the login page.

### Scenario 1.2 — Locked-out user sees the locked error
- **Priority:** P0
- **Tags:** @regression | @critical
- **Preconditions:** The login page is displayed and no credentials are prefilled.
- **Steps:**
  1. Fill the `Username` field with `locked_out_user` — expected: the username value is accepted.
  2. Fill the `Password` field with `secret_sauce` — expected: the password is masked and accepted.
  3. Activate the `Login` button — expected: login is rejected and an error is displayed.
- **Assertions:**
  - The error message `Epic sadface: Sorry, this user has been locked out.` is visible.
  - The browser remains on the login page and the login form is still available.
- **Edge cases considered:** A locked user must not be redirected to inventory; the error should be associated with the failed submission.

### Scenario 1.3 — Empty username submission shows a required-field error
- **Priority:** P1
- **Tags:** @regression
- **Preconditions:** The login page is displayed with both fields empty.
- **Steps:**
  1. Fill the `Password` field with `secret_sauce` — expected: the password value is accepted.
  2. Activate the `Login` button without entering a username — expected: submission is rejected with a username-required error.
- **Assertions:**
  - The error message `Epic sadface: Username is required` is visible.
  - The inventory page is not opened.
- **Edge cases considered:** The password is present, so the validation must specifically identify the missing username.

### Scenario 1.4 — Empty password submission shows a required-field error
- **Priority:** P1
- **Tags:** @regression
- **Preconditions:** The login page is displayed with both fields empty.
- **Steps:**
  1. Fill the `Username` field with `standard_user` — expected: the username value is accepted.
  2. Activate the `Login` button without entering a password — expected: submission is rejected with a password-required error.
- **Assertions:**
  - The error message `Epic sadface: Password is required` is visible.
  - The inventory page is not opened.
- **Edge cases considered:** The username is valid, so the validation must specifically identify the missing password.

### Scenario 1.5 — Invalid credentials are rejected
- **Priority:** P1
- **Tags:** @regression
- **Preconditions:** The login page is displayed and no credentials are prefilled.
- **Steps:**
  1. Fill the `Username` field with `invalid_user` — expected: the username value is accepted.
  2. Fill the `Password` field with `secret_sauce` — expected: the password is masked and accepted.
  3. Activate the `Login` button — expected: login is rejected and an invalid-credentials error is displayed.
- **Assertions:**
  - The error message `Epic sadface: Username and password do not match any user in this service` is visible.
  - The browser remains on the login page and the inventory page is not opened.
- **Edge cases considered:** The password matches the supplied common password, but the username is unknown; the response should be the generic invalid-credentials message.

## Not covered (and why)
- Logout and post-login inventory behavior are outside the requested login scenarios.
- Login behavior for other SauceDemo users is not covered because only `standard_user` and `locked_out_user` were requested.
- Accessibility and responsive-layout audits are not covered because this plan focuses on authentication outcomes.