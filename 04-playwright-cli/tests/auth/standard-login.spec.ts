// spec: specs/saucedemo-login.md — scenario 1.1
// seed: src/fixtures/base.ts (loginPage fixture navigates to /)
import { test, expect } from '../../src/fixtures/base';

test.describe('Login', () => {
  test('should login successfully with standard user @smoke @critical', async ({
    page,
    loginPage,
    inventoryPage,
    users,
  }) => {
    const { username, password } = users.standard;

    // 1. Type `standard_user` into the Username field.
    await loginPage.usernameInput.fill(username);
    await expect(loginPage.usernameInput).toHaveValue('standard_user');

    // 2. Type `secret_sauce` into the Password field.
    await loginPage.passwordInput.fill(password);
    await expect(loginPage.passwordInput).toHaveValue('secret_sauce');

    // 3. Click the Login button.
    await loginPage.loginButton.click();

    await inventoryPage.expectUrl();
    await expect(page).toHaveTitle('Swag Labs');
    await expect(inventoryPage.title).toBeVisible();
    await expect(inventoryPage.title).toHaveText('Products');
    await expect(inventoryPage.inventoryItems).toHaveCount(6);
    await expect(inventoryPage.openMenuButton).toBeVisible();
    await expect(inventoryPage.shoppingCartLink).toBeVisible();
    await expect(loginPage.errorMessage).toHaveCount(0);
    await expect(inventoryPage.sortDropdown).toHaveValue('az');
  });
});
