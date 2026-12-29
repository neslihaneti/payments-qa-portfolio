# Swag Labs (saucedemo.com) — Login Test Plan

## Application Overview

Swag Labs is a demo e-commerce storefront used for automation practice. The login page at
`https://www.saucedemo.com/` is the only entry point: an unauthenticated visitor sees a
username field, a password field, and a Login button. A successful sign-in redirects to
`/inventory.html` (the "Products" catalogue); every failure keeps the user on `/` and renders
a single inline error banner. The page conveniently lists its own accepted usernames and the
shared password, which makes it a good target for exercising both the happy path and the
validation/negative branches of an authentication flow.

## Environment & Prerequisites

- **Base URL:** `https://www.saucedemo.com/`
- **Shared password for all valid users:** `secret_sauce`
- **Workspace status:** `@playwright/test` 1.62.1 is installed, but there is **no
  `playwright.config.ts` and no seed test yet**. Both must be created before generation.
  The plan assumes a seed at `tests/seed.spec.ts` that navigates to the base URL.
- **Exploration method:** driven live with `playwright-cli` in a headed Chrome session
  (`-s=saucedemo`). Per the test-generation skill, generation should instead go through the
  seed test with `--debug=cli` so any future custom setup is captured.

## Element Reference (observed)

| Element | Stable locator | Notes |
|---|---|---|
| Username field | `[data-test="username"]` | `id=user-name`, `name=user-name`, `type=text`, placeholder "Username" |
| Password field | `[data-test="password"]` | `id=password`, `type=password`, placeholder "Password" |
| Login button | `[data-test="login-button"]` | `<input type="submit">`, `value="Login"` |
| Error banner | `[data-test="error"]` | `<h3>`, appears inside the form, only one at a time |
| Error dismiss (X) | `[data-test="error-button"]` | Closes the banner |
| Products page title | `[data-test="title"]` | A `<span>`, **not** a heading — the inventory page contains zero `h1`–`h6` elements, so `getByRole('heading')` does not match |
| Burger menu | `[data-test="open-menu"]` | Present only after login |
| Cart link | `[data-test="shopping-cart-link"]` | Present only after login |

### Locator strategy (verified live)

The **login page** is fully role-addressable — `getByRole('textbox', { name: 'Username' })`,
`getByRole('textbox', { name: 'Password' })` and `getByRole('button', { name: 'Login' })` all
resolve. Accessible names come from the placeholders: the form contains **no `<label>`
elements at all**, so `getByLabel()` matches nothing and must not be used.

The **inventory page** exposes no usable roles for its own content — the title is a `<span>`,
items are plain `<div>`s, and the cart is an `<a>` with no `href` — so those locators fall to
`getByTestId()`. That requires `testIdAttribute: 'data-test'` in `playwright.config.ts`.

The error banner is an unnamed `<h3>` and the Login button is an `<input>` rather than a
`<button>` element, so `[data-test]` remains the stable choice for the banner.

### Error-state styling

On every failed submission both inputs gain the classes `input_error form_input error` and two
`.error_icon` elements are injected (one per field). These are shared by all four failure
scenarios and are worth asserting at least once.

### Notable finding — cookie is set even when login is rejected

A `session-username` cookie is set for **`locked_out_user`** (`session-username=locked_out_user`)
even though the login is refused and the user stays on `/`. The `foo/bar` and empty-field cases
set **no** cookie at all. Consequently, absence of the `session-username` cookie is **not** a
valid "not logged in" assertion for scenario 1.2 — assert on the URL and the error banner
instead. This looks like an application quirk rather than intended behaviour and is flagged
here so the generation step does not encode a wrong expectation.

## Tag Taxonomy

Tags are declared in Playwright's `tag` option rather than baked into the test title, so they
stay filterable without polluting reports:

```ts
test('should login successfully with standard user', {
  tag: ['@smoke', '@regression', '@login', '@happy-path'],
}, async ({ page }) => { /* ... */ });
```

| Tag | Meaning | Applies to |
|---|---|---|
| `@smoke` | Critical path — must pass on every commit and before any deploy. Kept deliberately small. | 1.1, 1.5 |
| `@regression` | Full suite, run nightly and pre-release. Every scenario in this plan. | 1.1 – 1.5 |
| `@login` | Feature tag for the authentication area — lets the whole flow be run or skipped as a unit. | 1.1 – 1.5 |
| `@happy-path` | Successful, expected-use flow. | 1.1 |
| `@negative` | Submission is expected to be rejected by the application. | 1.2 – 1.5 |
| `@validation` | Rejection comes from client-side required-field validation rather than a credential check. | 1.3, 1.4 |

`@smoke` covers the two guarantees that must never silently break: a valid user can get in
(1.1), and an invalid one cannot (1.5). The locked-out and empty-field cases are real
requirements but degrade gracefully, so they sit in `@regression` only.

### Running by tag

```bash
npx playwright test --grep @smoke
npx playwright test --grep @regression
npx playwright test --grep "@login.*@negative"     # negative login cases only
npx playwright test --grep-invert @smoke           # everything except smoke
```

## Test Scenarios

### 1. Login

**Seed:** `tests/seed.spec.ts`

Every scenario starts from a fresh browser context on `https://www.saucedemo.com/` with no
cookies. Scenarios are independent and must never be chained.

---

#### 1.1. should-login-successfully-with-standard-user

**File:** `tests/login/should-login-successfully-with-standard-user.spec.ts`

**Tags:** `@smoke` `@regression` `@login` `@happy-path`

**Preconditions:**
- Browser is on `https://www.saucedemo.com/` with no active session cookie.
- The login form is visible with both fields empty.

**Steps:**
  1. Type `standard_user` into the Username field.
     - expect: the Username field has value `standard_user`.
  2. Type `secret_sauce` into the Password field.
     - expect: the Password field has value `secret_sauce`.
  3. Click the Login button.
     - expect: the page URL is `https://www.saucedemo.com/inventory.html`.
     - expect: the page title is `Swag Labs`.
     - expect: the `Products` page title (`getByTestId('title')`) is visible and reads `Products`.
     - expect: 6 inventory items (`[data-test="inventory-item"]`) are rendered.
     - expect: the burger menu (`[data-test="open-menu"]`) and cart link
       (`[data-test="shopping-cart-link"]`) are visible.
     - expect: no error banner (`[data-test="error"]`) is present.
     - expect: the sort dropdown defaults to `Name (A to Z)`.

---

#### 1.2. should-block-locked-out-user

**File:** `tests/login/should-block-locked-out-user.spec.ts`

**Tags:** `@regression` `@login` `@negative`

**Preconditions:**
- Browser is on `https://www.saucedemo.com/` with no active session cookie.

**Steps:**
  1. Type `locked_out_user` into the Username field.
     - expect: the Username field has value `locked_out_user`.
  2. Type `secret_sauce` into the Password field.
  3. Click the Login button.
     - expect: the page URL is still `https://www.saucedemo.com/` — no redirect occurs.
     - expect: the error banner `[data-test="error"]` is visible with the exact text
       `Epic sadface: Sorry, this user has been locked out.`
     - expect: the error dismiss button `[data-test="error-button"]` is visible.
     - expect: both input fields carry the `error` class and two `.error_icon` elements are shown.
     - expect: the `Products` page title is **not** present.
     - **Do not** assert on the `session-username` cookie here — see the finding above; the app
       sets it for this user despite rejecting the login.

---

#### 1.3. should-require-username-when-empty

**File:** `tests/login/should-require-username-when-empty.spec.ts`

**Tags:** `@regression` `@login` `@negative` `@validation`

**Preconditions:**
- Browser is on `https://www.saucedemo.com/` with no active session cookie.
- The Username field is left empty.

**Steps:**
  1. Leave the Username field empty.
     - expect: the Username field is empty.
  2. Type `secret_sauce` into the Password field.
  3. Click the Login button.
     - expect: the page URL is still `https://www.saucedemo.com/`.
     - expect: the error banner is visible with the exact text
       `Epic sadface: Username is required`.
     - expect: no `session-username` cookie is set.
     - expect: the `Products` page title is not present.

**Note:** submitting with *both* fields empty produces the same
`Epic sadface: Username is required` message — the username check runs first. This is worth a
short extra assertion inside the same test rather than a separate scenario.

---

#### 1.4. should-require-password-when-empty

**File:** `tests/login/should-require-password-when-empty.spec.ts`

**Tags:** `@regression` `@login` `@negative` `@validation`

**Preconditions:**
- Browser is on `https://www.saucedemo.com/` with no active session cookie.
- The Password field is left empty.

**Steps:**
  1. Type `standard_user` into the Username field.
     - expect: the Username field has value `standard_user`.
  2. Leave the Password field empty.
     - expect: the Password field is empty.
  3. Click the Login button.
     - expect: the page URL is still `https://www.saucedemo.com/`.
     - expect: the error banner is visible with the exact text
       `Epic sadface: Password is required`.
     - expect: no `session-username` cookie is set.
     - expect: the `Products` page title is not present.

---

#### 1.5. should-reject-invalid-credentials

**File:** `tests/login/should-reject-invalid-credentials.spec.ts`

**Tags:** `@smoke` `@regression` `@login` `@negative`

**Preconditions:**
- Browser is on `https://www.saucedemo.com/` with no active session cookie.

**Steps:**
  1. Type `foo` into the Username field.
     - expect: the Username field has value `foo`.
  2. Type `bar` into the Password field.
  3. Click the Login button.
     - expect: the page URL is still `https://www.saucedemo.com/`.
     - expect: the error banner is visible with the exact text
       `Epic sadface: Username and password do not match any user in this service`.
     - expect: the error message does **not** reveal which of the two fields was wrong.
     - expect: no `session-username` cookie is set.
     - expect: the `Products` page title is not present.

---

## Coverage Summary

| # | Scenario | Tags | Input | Outcome | URL after submit |
|---|---|---|---|---|---|
| 1.1 | standard user | `@smoke` `@regression` `@login` `@happy-path` | `standard_user` / `secret_sauce` | Redirect to Products | `/inventory.html` |
| 1.2 | locked out user | `@regression` `@login` `@negative` | `locked_out_user` / `secret_sauce` | "user has been locked out" | `/` |
| 1.3 | empty username | `@regression` `@login` `@negative` `@validation` | *(empty)* / `secret_sauce` | "Username is required" | `/` |
| 1.4 | empty password | `@regression` `@login` `@negative` `@validation` | `standard_user` / *(empty)* | "Password is required" | `/` |
| 1.5 | invalid credentials | `@smoke` `@regression` `@login` `@negative` | `foo` / `bar` | "do not match any user" | `/` |

## Out of Scope / Follow-up Candidates

Not covered by this plan, but observed during exploration and worth a future group:

- The other seeded accounts (`problem_user`, `performance_glitch_user`, `error_user`,
  `visual_user`), which log in successfully but degrade the inventory page in different ways.
- Dismissing the error banner via `[data-test="error-button"]` and confirming the fields
  reset to their non-error styling.
- Logging out through the burger menu and confirming the session cookie is cleared.
- Deep-linking to `/inventory.html` without authenticating.
- 4 console errors are logged on `/inventory.html` after a successful login; investigate
  before adding any "no console errors" assertion to the suite.
