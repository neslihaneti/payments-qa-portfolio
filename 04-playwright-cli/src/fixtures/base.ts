import { test as baseTest } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage';
import { InventoryPage } from '../pages/InventoryPage';
import users from '../../tests/data/users.json';

export { expect } from '@playwright/test';

type Credentials = { username: string; password: string };

type Fixtures = {
  loginPage: LoginPage;
  inventoryPage: InventoryPage;
  users: typeof users.users;
};

/**
 * Every spec imports `test` and `expect` from here rather than from
 * @playwright/test, so page objects and test data arrive as fixtures.
 *
 * `loginPage` navigates to the sign-in form, which is the state every
 * scenario in specs/saucedemo-login.md starts from.
 */
export const test = baseTest.extend<Fixtures>({
  loginPage: async ({ page }, use) => {
    const loginPage = new LoginPage(page);
    await loginPage.goto();
    await use(loginPage);
  },

  inventoryPage: async ({ page }, use) => {
    await use(new InventoryPage(page));
  },

  users: async ({}, use) => {
    await use(users.users);
  },
});

export type { Credentials };
