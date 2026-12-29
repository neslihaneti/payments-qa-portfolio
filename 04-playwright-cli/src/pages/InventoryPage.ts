import { type Locator, type Page } from '@playwright/test';
import { BasePage } from './BasePage';

/**
 * The product catalogue at `/inventory.html`, reached after a successful login.
 *
 * This page exposes no usable ARIA roles for its own content — the "Products"
 * caption is a <span> (the page has zero headings), items are plain <div>s and
 * the cart is an <a> without an href — so these locators fall to getByTestId,
 * backed by `testIdAttribute: 'data-test'` in playwright.config.ts.
 */
export class InventoryPage extends BasePage {
  readonly title: Locator;
  readonly inventoryItems: Locator;
  readonly shoppingCartLink: Locator;
  readonly openMenuButton: Locator;
  readonly sortDropdown: Locator;

  constructor(page: Page) {
    super(page, '/inventory.html');
    this.title = page.getByTestId('title');
    this.inventoryItems = page.getByTestId('inventory-item');
    this.shoppingCartLink = page.getByTestId('shopping-cart-link');
    this.openMenuButton = page.getByTestId('open-menu');
    this.sortDropdown = page.getByTestId('product-sort-container');
  }
}
