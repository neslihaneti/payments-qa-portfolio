import { test, expect } from '../../src/fixtures/base';
import { LoginPage } from '../../src/pages/LoginPage';
import users from '../data/users.json';

test.describe('Standard user login', () => {
  test('logs in and opens the inventory page @smoke @critical', async ({ page }) => {
    const login = new LoginPage(page);
    await login.goto();
    const inventory = await login.loginAs(users.standard);

    await expect(inventory.productsHeading).toBeVisible();
    await expect(page).toHaveURL('https://www.saucedemo.com/inventory.html');
  });
});