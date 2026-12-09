import { Page, expect, test } from '@playwright/test';

const password = process.env['DEMO_PASSWORD'] ?? '';

async function signIn(page: Page, who: string) {
  await page.goto('/login');
  await page.getByLabel('Email').fill(`${who}@procureflow.example`);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
}

test('employee submits a requisition and the department manager approves it', async ({ browser }) => {
  const title = `E2E chairs ${Date.now()}`;
  const employee = await (await browser.newContext()).newPage();
  await signIn(employee, 'employee.it');
  await employee.goto('/');
  await employee.getByRole('link', { name: 'Requisitions' }).click();
  await employee.getByRole('link', { name: 'New requisition' }).click();
  await employee.getByLabel('Title').fill(title);
  await employee.getByLabel('SKU').fill('CH-1');
  await employee.getByLabel('Description').fill('Office chair');
  await employee.getByLabel('Estimated unit price').fill('90');
  await employee.getByRole('button', { name: 'Save draft' }).click();
  await employee.getByRole('button', { name: 'Submit for approval' }).click();
  await expect(employee.getByText('Pending approval').first()).toBeVisible();

  const manager = await (await browser.newContext()).newPage();
  await signIn(manager, 'manager.it');
  await manager.getByRole('link', { name: 'Requisitions' }).click();
  await manager.getByLabel('Search').fill(title);
  await manager.getByRole('button', { name: 'Apply' }).click();
  await manager.locator('tbody a').first().click();
  await manager.getByRole('button', { name: 'Approve' }).click();
  await expect(manager.getByRole('heading', { level: 1 })).toContainText('Approved');
});

test('a supplier cannot open internal screens', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Email').fill('supplier@contoso.example');
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('link', { name: 'Purchase orders' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Reports' })).toHaveCount(0);
});
