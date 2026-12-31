import { expect, test, type Locator, type Page } from '@playwright/test';

const username = process.env.E2E_USERNAME;
const password = process.env.E2E_PASSWORD;
const apiBaseUrl = (process.env.E2E_API_BASE_URL ?? 'http://127.0.0.1:8080/api').replace(/\/$/, '');
const runId = Date.now().toString(36).toUpperCase();
const prefix = `E2E-${runId}`;
const today = new Date().toISOString().slice(0, 10);

async function selectOption(page: Page, label: string, value: string, scope: Page | Locator = page, index = 0) {
  await scope.getByRole('combobox', { name: label }).nth(index).click();
  await page.getByRole('option', { name: value, exact: true }).click();
}

async function selectOptionContaining(
  page: Page,
  label: string,
  text: string,
  scope: Page | Locator = page,
  index = 0,
) {
  await scope.getByRole('combobox', { name: label }).nth(index).click();
  await page.getByRole('option').filter({ hasText: text }).first().click();
}

async function selectOptionAt(page: Page, index: number, value: string, scope: Page | Locator = page) {
  await scope.getByRole('combobox').nth(index).click();
  await page.getByRole('option', { name: value, exact: true }).click();
}

async function selectOptionContainingAt(
  page: Page,
  index: number,
  text: string,
  scope: Page | Locator = page,
) {
  await scope.getByRole('combobox').nth(index).click();
  await page.getByRole('option').filter({ hasText: text }).first().click();
}

async function createMaster(
  page: Page,
  master: string,
  codeSuffix: string,
  details: (dialog: Locator) => Promise<void>,
) {
  await page.goto('/masters');
  await selectOption(page, 'Master', master);
  await page.getByRole('button', { name: /^Add / }).click();
  const dialog = page.getByRole('dialog');
  const code = `${prefix}-${codeSuffix}`;
  await dialog.getByRole('textbox', { name: 'Code', exact: true }).fill(code);
  await dialog.getByRole('textbox', { name: 'Name', exact: true }).fill(`${prefix} ${codeSuffix}`);
  await details(dialog);
  await dialog.getByRole('button', { name: 'Save master' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(page.getByRole('row').filter({ hasText: code })).toBeVisible();
  return { code, name: `${prefix} ${codeSuffix}` };
}

test('authenticated Forms E2E across Phases 1–10', async ({ page, request }) => {
  test.skip(!username || !password, 'Set E2E_USERNAME and E2E_PASSWORD locally to enable full workflow tests.');
  test.setTimeout(300_000);

  const serverErrors: string[] = [];
  page.on('response', (response) => {
    if (response.status() >= 500) serverErrors.push(`${response.status()} ${response.url()}`);
  });

  await test.step('Phase 1: authenticate and verify protected workspace/admin route', async () => {
    await page.goto('/login');
    await page.getByLabel('Username').fill(username!);
    await page.getByLabel('Password').fill(password!);
    await page.getByRole('button', { name: 'Sign in' }).click();
    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(page.getByRole('heading', { name: 'Operations dashboard' })).toBeVisible();
    await page.goto('/admin/roles');
    await expect(page.locator('main h1, main h2, main h3').first()).toBeVisible();
  });

  const supplier = await test.step('Phase 2: create uniquely prefixed required masters', async () => {
    const newSupplier = await createMaster(page, 'Suppliers', 'SUP', async (dialog) => {
      await selectOption(page, 'Supplier type', 'PADDY SUPPLIER', dialog);
    });
    const variety = await createMaster(page, 'Paddy varieties', 'VAR', async () => {});
    const paddyWarehouse = await createMaster(page, 'Warehouses', 'PDY-WH', async (dialog) => {
      await selectOption(page, 'Warehouse type', 'PADDY GODOWN', dialog);
      await dialog.getByLabel('Capacity (kg)').fill('100000');
    });
    const riceWarehouse = await createMaster(page, 'Warehouses', 'RICE-WH', async (dialog) => {
      await selectOption(page, 'Warehouse type', 'RICE GODOWN', dialog);
      await dialog.getByLabel('Capacity (kg)').fill('100000');
    });
    const riceProduct = await createMaster(page, 'Products', 'RICE', async (dialog) => {
      await selectOption(page, 'Category', 'RICE', dialog);
      await selectOption(page, 'Stock unit', 'KG', dialog);
      await dialog.getByLabel('HSN code').fill('10063010');
    });
    const customer = await createMaster(page, 'Customers', 'CUS', async (dialog) => {
      await selectOption(page, 'Customer type', 'OTHER', dialog);
    });
    return { ...newSupplier, variety, paddyWarehouse, riceWarehouse, riceProduct, customer };
  });

  let purchaseNumber = '';
  await test.step('Phase 3: complete a purchase and receive paddy stock', async () => {
    await page.goto('/purchases');
    await page.getByRole('button', { name: 'New purchase' }).click();
    const form = page.getByRole('dialog', { name: 'New paddy purchase' });
    await form.getByLabel('Purchase date').fill(today);
    await selectOptionContainingAt(page, 0, supplier.name, form);
    const vehicleSuffix = String(Date.now() % 10_000).padStart(4, '0');
    await form.getByLabel('Vehicle registration').fill(`AP09ZZ${vehicleSuffix}`);
    await form.getByLabel('Driver name').fill(`${prefix} Driver`);
    await selectOptionContainingAt(page, 2, supplier.variety.name, form);
    await form.getByLabel('Expected quantity (kg)').fill('1000');
    await form.getByLabel('Rate').fill('1000');
    await selectOptionAt(page, 3, 'Per quintal', form);
    await form.getByLabel('Remarks').fill(`${prefix} purchase`);
    await form.getByRole('button', { name: 'Save draft' }).click();
    await expect(form).toHaveCount(0);

    const row = page.getByRole('row').filter({ hasText: supplier.code }).first();
    await expect(row).toBeVisible();
    purchaseNumber = (await row.innerText()).split(/\s+/)[0];
    const details = page.getByRole('dialog', { name: 'Purchase details' });
    if (await details.count() === 0) {
      await row.getByRole('button', { name: 'View details' }).click();
    }
    await details.getByRole('button', { name: 'Mark vehicle arrived' }).click();

    await details.getByRole('button', { name: 'Record first weighment' }).click();
    let actionDialog = page.getByRole('dialog', { name: 'Record vehicle weighment' });
    await actionDialog.getByLabel('Vehicle weight (kg)').fill('1500');
    await actionDialog.getByRole('button', { name: 'Confirm' }).click();
    await expect(actionDialog).toHaveCount(0);

    await details.getByRole('button', { name: 'Record quality inspection' }).click();
    actionDialog = page.getByRole('dialog', { name: 'Paddy quality inspection' });
    await actionDialog.getByLabel('Moisture (%)').fill('1');
    await actionDialog.getByLabel('Foreign material (%)').fill('0');
    await actionDialog.getByLabel('Damaged grain (%)').fill('0');
    await actionDialog.getByLabel('Inspection remarks').fill(`${prefix} inspection`);
    await actionDialog.getByRole('button', { name: 'Confirm' }).click();
    await expect(actionDialog).toHaveCount(0);

    await details.getByRole('button', { name: 'Accept paddy' }).click();
    await details.getByRole('button', { name: 'Record unloading' }).click();
    actionDialog = page.getByRole('dialog', { name: 'Record paddy unloading' });
    await selectOptionContainingAt(page, 0, supplier.paddyWarehouse.name, actionDialog);
    await actionDialog.getByRole('button', { name: 'Confirm' }).click();
    await expect(actionDialog).toHaveCount(0);

    await details.getByRole('button', { name: 'Record second weighment' }).click();
    actionDialog = page.getByRole('dialog', { name: 'Record vehicle weighment' });
    await actionDialog.getByLabel('Vehicle weight (kg)').fill('500');
    await selectOptionAt(page, 0, 'Empty', actionDialog);
    await actionDialog.getByRole('button', { name: 'Confirm' }).click();
    await expect(actionDialog).toHaveCount(0);

    await details.getByRole('button', { name: 'Complete & receive stock' }).click();
    actionDialog = page.getByRole('dialog', { name: 'Complete purchase and receive stock' });
    await actionDialog.getByRole('spinbutton').first().fill('1000');
    await actionDialog.getByRole('button', { name: 'Confirm' }).click();
    await expect(actionDialog).toHaveCount(0);
    await expect(details.getByText('COMPLETED')).toBeVisible();
  });

  let productionNumber = '';
  await test.step('Phase 4: mill paddy and post finished product', async () => {
    await page.goto('/production');
    await page.getByLabel('Production date').fill(today);
    await selectOptionContaining(page, 'Paddy lot', purchaseNumber);
    await page.getByLabel('Input paddy (kg)').fill('500');
    await selectOptionContaining(page, 'Output warehouse', supplier.riceWarehouse.name);
    await page.getByLabel('Production line').fill(`${prefix} line`);
    await page.getByLabel('Operator').fill(`${prefix} operator`);
    await page.getByLabel('Remarks').fill(`${prefix} production`);
    await page.getByRole('button', { name: 'Issue paddy and create batch' }).click();

    const batchRow = page.getByRole('row').filter({ hasText: `${prefix} line` }).first();
    await expect(batchRow).toBeVisible();
    productionNumber = (await batchRow.innerText()).split(/\s+/)[0];
    await batchRow.click();
    await selectOptionContaining(page, 'Output', 'RICE');
    await selectOptionContaining(page, 'Product', supplier.riceProduct.name);
    await page.getByLabel('Measured kg').fill('400');
    await page.getByLabel('NRV / kg').fill('20');
    await page.getByRole('button', { name: 'Save measured outputs' }).click();
    await page.getByLabel('Process loss (kg)').fill('100');
    await selectOption(page, 'Cost allocation', 'By weight');
    await page.getByRole('button', { name: 'Complete batch and post stock' }).click();
    await expect(page.getByText(productionNumber)).toBeVisible();
  });

  await test.step('Phase 5: verify inventory balances, ledger, and reconciliation', async () => {
    await page.goto('/inventory');
    await expect(page.getByRole('heading', { name: /inventory/i })).toBeVisible();
    await expect(page.getByText(supplier.riceProduct.code)).toBeVisible();
    await expect(page.getByText(/reconciliation/i).first()).toBeVisible();
  });

  let invoiceNumber = '';
  await test.step('Phase 6: create a sales order, dispatch stock, and generate invoice', async () => {
    await page.goto('/sales');
    await selectOptionContaining(page, 'Customer', supplier.customer.name);
    await page.getByLabel('Order date').fill(today);
    await selectOptionContaining(page, 'Product', supplier.riceProduct.name);
    await selectOptionContaining(page, 'Warehouse', supplier.riceWarehouse.name);
    await page.getByLabel('Quantity kg').fill('50');
    await page.getByLabel('Rate / kg').fill('20');
    await page.getByRole('button', { name: 'Create order' }).click();

    const orderRow = page.getByRole('row').filter({ hasText: supplier.customer.name }).first();
    await expect(orderRow).toBeVisible();
    await orderRow.click();
    await page.getByLabel('Dispatch kg').fill('50');
    await page.getByLabel('Dispatch date').fill(today);
    await page.getByLabel('Vehicle number').fill(`${prefix}-DLV`);
    await page.getByLabel('Driver').fill(`${prefix} dispatch`);
    await page.getByLabel('Tare kg').fill('200');
    await page.getByRole('button', { name: 'Post dispatch and generate invoice' }).click();
    const invoiceRow = page.getByRole('row').filter({ hasText: supplier.customer.name }).last();
    await expect(invoiceRow).toBeVisible();
    invoiceNumber = (await invoiceRow.innerText()).split(/\s+/)[0];
    expect(invoiceNumber).toMatch(/^INV\//);
  });

  await test.step('Phase 7: record test supplier payment, customer receipt, and expense', async () => {
    await page.goto('/finance');
    await expect(page.getByRole('heading', { name: /finance|payments/i }).first()).toBeVisible();

    await selectOption(page, 'Supplier', supplier.name);
    await page.getByLabel('Payment date').fill(today);
    await page.getByLabel('Amount (INR)').first().fill('50');
    await selectOption(page, 'Payment mode', 'CASH');
    await page.getByLabel('Reference number').first().fill(`${prefix}-PAY`);
    await page.getByRole('button', { name: 'Record payment' }).click();
    await expect(page.getByText(`${prefix}-PAY`)).toBeVisible();

    await selectOption(page, 'Customer', supplier.customer.name);
    await page.getByLabel('Receipt date').fill(today);
    await page.getByLabel('Amount (INR)').last().fill('50');
    await selectOption(page, 'Payment mode', 'CASH');
    await page.getByLabel('Reference number').last().fill(`${prefix}-REC`);
    await page.getByRole('button', { name: 'Record receipt' }).click();
    await expect(page.getByText(`${prefix}-REC`)).toBeVisible();

    await page.getByLabel('Expense date').fill(today);
    await selectOption(page, 'Category', 'OTHER');
    await page.getByLabel('Amount (INR)').last().fill('1');
    await selectOption(page, 'Payment mode', 'CASH');
    await page.getByLabel('Vendor / payee').fill(`${prefix} vendor`);
    await page.getByLabel('Description').fill(`${prefix} expense`);
    await page.getByRole('button', { name: 'Record expense' }).click();
    await expect(page.getByText(`${prefix} expense`)).toBeVisible();
  });

  await test.step('Phase 8: run date-bounded finance and GST reports', async () => {
    await page.getByLabel('Report from').fill(today);
    await page.getByLabel('Report to / ageing as of').fill(today);
    await expect(page.getByText(`${prefix}-PAY`)).toBeVisible();
    await expect(page.getByText(`${prefix}-REC`)).toBeVisible();
  });

  await test.step('Phase 9: verify the finalization API documentation is available', async () => {
    const response = await request.get(`${apiBaseUrl.replace(/\/api$/, '')}/swagger-ui/index.html`);
    expect(response.status()).toBe(200);
  });

  await test.step('Phase 10: run optional CMR agreement, receipt, linked milling, and delivery', async () => {
    await page.goto('/cmr');
    const disabled = page.getByText(/Custom milling is disabled/);
    if (await disabled.isVisible().catch(() => false)) {
      test.info().annotations.push({ type: 'phase-10', description: 'CMR is disabled; optional phase skipped.' });
      return;
    }

    const agreement = `${prefix}-CMR`;
    await page.getByLabel('Agreement number').fill(agreement);
    await page.getByLabel('Owner name').fill(`${prefix} client`);
    await page.getByLabel('Owner code').fill(`${prefix}-OWNER`);
    await page.getByLabel('Owner contact').fill('9000000000');
    await page.getByLabel('Target OTR (%)').fill('65');
    await page.getByLabel('Milling charge (₹ / quintal)').fill('100');
    await page.getByLabel('RICE share').fill('100');
    await page.getByLabel('HUSK share').fill('100');
    await page.getByLabel('BRAN share').fill('100');
    await page.getByLabel('BROKEN RICE share').fill('100');
    await page.getByLabel('OTHER share').fill('100');
    await page.getByRole('button', { name: 'Save agreement terms' }).click();
    await expect(page.getByText(agreement)).toBeVisible();

    await selectOptionContaining(page, 'Agreement', agreement, page, 0);
    await page.getByLabel('Paddy lot number').fill(`${prefix}-CMR-LOT`);
    await selectOptionContaining(page, 'Variety', supplier.variety.name);
    await selectOptionContaining(page, 'Warehouse', supplier.paddyWarehouse.name);
    await page.getByLabel('Received date').fill(today);
    await page.getByLabel('Quantity (kg)').first().fill('500');
    await page.getByLabel('Remarks').first().fill(`${prefix} CMR receipt`);
    await page.getByRole('button', { name: 'Post paddy receipt' }).click();
    await expect(page.getByText(`${prefix}-CMR-LOT`)).toBeVisible();

    await selectOptionContaining(page, 'Client paddy lot', `${prefix}-CMR-LOT`);
    await page.getByLabel('Input (kg)').fill('500');
    await selectOptionContaining(page, 'Output warehouse', supplier.riceWarehouse.name);
    await page.getByLabel('Production line').last().fill(`${prefix} CMR line`);
    await page.getByLabel('Operator').last().fill(`${prefix} CMR operator`);
    await page.getByLabel('Remarks').last().fill(`${prefix} CMR batch`);
    await page.getByRole('button', { name: 'Start batch' }).click();

    await page.goto('/production');
    const cmrBatch = page.getByRole('row').filter({ hasText: `${prefix} CMR line` }).first();
    await expect(cmrBatch).toBeVisible();
    await cmrBatch.click();
    await selectOptionContaining(page, 'Product', supplier.riceProduct.name);
    await page.getByLabel('Measured kg').fill('400');
    await page.getByLabel('NRV / kg').fill('20');
    await page.getByRole('button', { name: 'Save measured outputs' }).click();
    await page.getByLabel('Process loss (kg)').fill('100');
    await selectOption(page, 'Cost allocation', 'By weight');
    await page.getByRole('button', { name: 'Complete batch and post stock' }).click();

    await page.goto('/cmr');
    await selectOptionContaining(page, 'Agreement', agreement, page, 1);
    await page.getByLabel('Delivery receipt reference').fill(`${prefix}-DELIVERY`);
    await selectOptionContaining(page, 'Product', supplier.riceProduct.name);
    await selectOptionContaining(page, 'Warehouse', supplier.riceWarehouse.name);
    await page.getByLabel('Quantity (kg)').last().fill('50');
    await page.getByRole('button', { name: 'Post delivery' }).click();
    await expect(page.getByText(`${prefix}-DELIVERY`)).toBeVisible();

    await selectOptionContaining(page, 'Agreement', agreement, page, 2);
    await page.getByLabel('Receipt date').fill(today);
    await page.getByLabel('Amount (₹)').fill('100');
    await selectOption(page, 'Payment mode BANK TRANSFER', 'BANK TRANSFER');
    await page.getByLabel('Reference number').fill(`${prefix}-CMR-REC`);
    await page.getByRole('button', { name: 'Post receipt' }).click();
    await expect(page.getByText(`${prefix}-CMR-REC`)).toBeVisible();
  });

  expect(serverErrors, 'Unexpected backend errors in the phase workflow').toEqual([]);
});
