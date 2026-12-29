# 04 · Playwright CLI from Claude Code

> My own practice project (August 2026) on a public demo shop, saucedemo.com.

This is the same idea as the Playwright MCP project, but without an MCP server. Claude Code drives the browser with
**Playwright CLI commands**: it opens a page, reads the elements and drafts a test. The skill files that teach Claude Code
these commands belong to the Playwright CLI tool, so they are not copied here.

- Test plan written from exploration: `specs/saucedemo-login.md`
- Generated and reviewed test: `tests/auth/standard-login.spec.ts`, with page objects in `src/pages` and fixtures in
  `src/fixtures`

## Run the test

```bash
npm ci
npx playwright install chromium
npm test
```

Real output:

```text
[1/1] [chromium] › tests/auth/standard-login.spec.ts › Login › should login successfully with standard user @smoke @critical
  1 passed (699ms)
```

See the [Playwright MCP exercise](../03-playwright-mcp-agents/) for the planner, generator and healer agents.
