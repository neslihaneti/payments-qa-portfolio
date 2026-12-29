# 03 · Playwright MCP: AI agents that plan, generate and heal tests

> My own practice project (August 2026) on a public demo shop, saucedemo.com.

## The idea

Playwright's MCP server gives an AI agent browser actions through the page's accessibility tree. Three agents do the
work:

| Agent | File | What it does |
|---|---|---|
| planner | `.github/agents/playwright-test-planner.agent.md` | explores the app and writes a test plan (`specs/saucedemo-login.md`) |
| generator | `.github/agents/playwright-test-generator.agent.md` | turns a plan scenario into a Playwright test (`tests/auth/standard-login.spec.ts`) |
| healer | `.github/agents/playwright-test-healer.agent.md` | diagnoses a failing test and repairs it without weakening it |

- The MCP server is configured in `.vscode/mcp.json` (`npx playwright run-test-mcp-server`).
- The rules every agent must follow are in `AGENTS.md`: page objects in `src/pages`, fixtures in `src/fixtures`, data
  in `tests/data`, role-based locators, no fixed waits.
- I review every generated test. The agents help with exploration and first drafts; assertions and business rules
  stay my responsibility.

## Run it

```bash
npm ci && npx playwright install chromium
npx playwright test --project=chromium      # needs internet: the tests open saucedemo.com
```

## What is inside

| File | What it is |
|---|---|
| `.vscode/mcp.json` | starts Playwright's test MCP server for the agents (stdio) |
| `.github/agents/*.agent.md` | the planner, generator and healer: their tools, model and rules |
| `AGENTS.md` | project rules for every agent (same file as `.github/copilot-instructions.md`) |
| `specs/saucedemo-login.md` | the planner's output: my prompt at the top, then 5 login scenarios with priority and tags |
| `tests/seed.spec.ts` | the seed test the agents start from: the login page loads |
| `tests/auth/standard-login.spec.ts` | the generated test for scenario 1.1 |
| `src/pages/` | page objects (`BasePage`, `LoginPage`, `InventoryPage`); `loginAs` returns the next page |
| `src/fixtures/base.ts` | the test base every spec imports from |
| `tests/data/users.json` | test data, kept out of the tests |

## Current status

- The planner wrote 5 scenarios; only **1.1** is a test today. 1.2–1.5 are in the plan only.

## Real output

```text
  ✓  1 [chromium] › tests/seed.spec.ts:4:7 › Seed — environment baseline @smoke › SauceDemo login page loads (430ms)
  ✓  2 [chromium] › tests/auth/standard-login.spec.ts:6:7 › Standard user login › logs in and opens the inventory page @smoke @critical (516ms)

  2 passed (1.0s)
```

Compare this with the [Playwright CLI exercise](../04-playwright-cli/) using Claude Code.
