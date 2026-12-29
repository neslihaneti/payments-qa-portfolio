import { expect, type Page } from '@playwright/test';

/**
 * Shared behaviour for every page object.
 *
 * Subclasses pass the path they are reachable at; `goto()` and `expectUrl()`
 * resolve it against the `baseURL` configured in playwright.config.ts.
 */
export abstract class BasePage {
  protected constructor(
    protected readonly page: Page,
    protected readonly path: string,
  ) {}

  async goto(): Promise<void> {
    await this.page.goto(this.path);
  }

  async expectUrl(): Promise<void> {
    await expect(this.page).toHaveURL(this.path);
  }
}
