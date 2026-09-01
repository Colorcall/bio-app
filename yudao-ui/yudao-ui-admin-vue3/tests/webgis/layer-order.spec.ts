import { test, expect } from '@playwright/test';

// Helper: wait for getLayerStack to return a non-empty array
async function waitForLayerStack(page) {
  await page.waitForFunction(() => typeof (window as any).__webgis?.getLayerStack === 'function', {}, { timeout: 30000 });
  await page.waitForFunction(() => {
    try {
      const arr = (window as any).__webgis?.getLayerStack?.() || [];
      return Array.isArray(arr) && arr.length > 0;
    } catch {
      return false;
    }
  }, {}, { timeout: 60000 });
}

// Assert that all group 0 (raster) come before any group 1 (vector)
function assertRasterBelowVector(stack: Array<{ index: number; group: number }>) {
  const rasterMaxIndex = Math.max(-1, ...stack.filter(s => s.group === 0).map(s => s.index));
  const vectorMinIndex = Math.min(...stack.filter(s => s.group === 1).map(s => s.index));
  if (isFinite(vectorMinIndex)) {
    expect(rasterMaxIndex).toBeLessThanOrEqual(vectorMinIndex);
  }
}

// Assert backendOrder is ascending within each group (ignoring Infinity)
function assertBackendOrderWithinGroups(stack: Array<{ group: number; backendOrder: number }>) {
  for (const g of [0, 1]) {
    const within = stack.filter(s => s.group === g && Number.isFinite(s.backendOrder)).map(s => s.backendOrder);
    for (let i = 1; i < within.length; i++) {
      expect(within[i - 1]).toBeLessThanOrEqual(within[i]);
    }
  }
}

test.describe('WebGIS layer order', () => {
  test.beforeEach(async ({ page }) => {
    // Set tenant for multi-tenancy before any script runs
    await page.addInitScript(() => {
      try {
        localStorage.setItem('tenantId', '1');
      } catch {}
    });
    await page.goto('/webgis/mapview', { waitUntil: 'domcontentloaded', timeout: 90_000 });
  });

  test('raster layers always below vector layers and ordering respected', async ({ page }) => {
    await waitForLayerStack(page);

    const stack = await page.evaluate(() => (window as any).__webgis.getLayerStack());

    // Basic shape
    expect(Array.isArray(stack)).toBeTruthy();

    // Raster below vector
    assertRasterBelowVector(stack);

    // Ordering within groups
    assertBackendOrderWithinGroups(stack);
  });
});
