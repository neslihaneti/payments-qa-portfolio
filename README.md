# Payments QA Portfolio

Five small test automation projects: API error codes, a split payment service, browser tests with AI agents, and an
exam platform tested through its UI, API and database.

I built them on my own time to practice and to show how I test. The services, rules, error codes and data are invented.
Nothing here is code or data from an employer. I used AI assistants to help write the code, and I reviewed and ran it.

| Project | Tools | What the tests show |
|---|---|---|
| [01 · Case management error codes](01-case-management-error-codes/) | Karate, Java, Maven | Every wrong input gets its documented error code. A version with a bug returns 500, and the tests catch it. |
| [02 · Split payment and AI test design](02-split-payment-ai-test-design/) | pytest, requests, jsonschema | Payment parts arrive through three channels and must add up exactly. A 4-cent rounding bug is caught, and so is wrong AI-generated test data. |
| [03 · Playwright MCP agents](03-playwright-mcp-agents/) | Playwright, TypeScript, MCP | AI agents write a test plan and a login test under strict project rules. |
| [04 · Playwright CLI](04-playwright-cli/) | Playwright, TypeScript, Claude Code | The same kind of login test, made without an MCP server. |
| [05 · SAT practice platform](05-sat-practice/) | Selenium, Cucumber, TestNG, REST Assured, SQL, JMeter | The student sees the right score, and the API score matches the stored one. |

Projects 01, 02 and 05 start their own mock service. Projects 03 and 04 use the public demo shop saucedemo.com.

## Run

| Project | Needs | Command, inside the project folder |
|---|---|---|
| 01 | Java 17+, Maven | `mvn test` |
| 02 | Python 3.10+ | `pip install -r requirements.txt && pytest` |
| 03 | Node 20+, internet | `npm ci && npx playwright install chromium && npx playwright test --project=chromium` |
| 04 | Node 20+, internet | `npm ci && npx playwright install chromium && npm test` |
| 05 | Java 17+, Maven, Chrome | `mvn test` |

GitHub Actions runs each project as a separate job on every push and pull request.
