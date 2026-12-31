import { expect, test } from '@playwright/test';

const username = process.env.E2E_USERNAME;
const password = process.env.E2E_PASSWORD;
const apiBaseUrl = (process.env.E2E_API_BASE_URL ?? 'http://127.0.0.1:8080/api').replace(/\/$/, '');

test('backend health endpoint reports UP', async ({ request }) => {
  const response = await request.get(`${apiBaseUrl.replace(/\/api$/, '')}/actuator/health`);

  expect(response.status()).toBe(200);
  expect((await response.json()).status).toBe('UP');
});

test('unauthenticated users are redirected to sign in', async ({ page }) => {
  await page.goto('/dashboard');

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible();
});

test('sign-in form validates missing credentials', async ({ page }) => {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Sign in' }).click();

  await expect(page.getByText('Enter your username.')).toBeVisible();
  await expect(page.getByText('Enter your password.')).toBeVisible();
});

test('signed-in user can open every navigation module granted by their role', async ({ page }) => {
  test.skip(!username || !password, 'Set E2E_USERNAME and E2E_PASSWORD to enable authenticated checks.');

  const serverErrors: string[] = [];
  page.on('response', (response) => {
    if (response.status() >= 500) {
      serverErrors.push(`${response.status()} ${response.url()}`);
    }
  });

  await page.goto('/login');
  await page.getByLabel('Username').fill(username!);
  await page.getByLabel('Password').fill(password!);
  await page.getByRole('button', { name: 'Sign in' }).click();

  await expect(page).toHaveURL(/\/(dashboard|change-password)$/);
  if (new URL(page.url()).pathname === '/change-password') {
    throw new Error('The test account requires a password change; complete it before running authenticated checks.');
  }

  await expect(page.getByRole('heading', { name: 'Operations dashboard' })).toBeVisible();
  const moduleLinks = await page.locator('nav a[href^="/"]').evaluateAll((anchors) =>
    [...new Set(anchors.map((anchor) => (anchor as HTMLAnchorElement).getAttribute('href')))]
      .filter((href): href is string => Boolean(href) && href !== '/dashboard'),
  );

  expect(moduleLinks.length, 'At least one module navigation link should be available').toBeGreaterThan(0);
  for (const href of moduleLinks) {
    await page.goto(href);
    await expect(page.locator('main h1, main h2, main h3, main h4, main h5, main h6').first(),
      `Expected a page heading at ${href}`).toBeVisible();
  }

  expect(serverErrors, 'Unexpected server errors while loading authenticated pages').toEqual([]);
});
