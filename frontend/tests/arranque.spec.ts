import { test, expect } from "@playwright/test";

for (const width of [390, 820, 1440]) {
  test(`apertura de Vala a ${width}px`, async ({ page }) => {
    await page.setViewportSize({width, height: width === 390 ? 844 : 900});
    let release!: () => void;
    const pending = new Promise<void>(resolve => { release = resolve; });
    await page.route("**/api/v1/me", async route => {
      await pending;
      await route.fulfill({status:401, body:"{}"});
    });
    await page.goto("/");
    const splash = page.locator(".vala-splash");
    await expect(splash).toBeVisible();
    await expect(splash.locator("img")).toHaveAttribute("src", "/logo/VALA-LGOO.png");
    await expect(splash.locator("img")).toBeVisible();
    await expect(splash.locator("path")).toHaveCount(0);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    release();
    await expect(page.getByRole("heading", {name:"Iniciar sesión"})).toBeVisible();
    await expect(page.locator(".album-photo img")).toHaveAttribute("src", "/logo/VALA-LGOO.png");
    await expect(page.locator(".album-photo img")).toBeVisible();
    await expect(page).toHaveTitle("Iniciar sesión · Vala");
    await page.getByRole("button", {name:"Crear cuenta",exact:true}).click();
    await expect(splash).toHaveCount(0);
    await expect(page).toHaveTitle("Crear cuenta · Vala");
  });
}

test("el logo permanece unos dos segundos con una respuesta rápida", async ({page}) => {
  await page.clock.install();
  await page.route("**/api/v1/me", route => route.fulfill({status:401, body:"{}"}));
  await page.goto("/");
  const splash = page.locator(".vala-splash");
  await expect(splash).toBeVisible();
  await page.clock.runFor(1000);
  await expect(splash).toBeVisible();
  await page.clock.runFor(1200);
  await expect(page.getByRole("heading", {name:"Iniciar sesión"})).toBeVisible();
});

test("el arranque reintenta la carga privada y respeta movimiento reducido", async ({page}) => {
  await page.emulateMedia({reducedMotion:"reduce"});
  await page.route("**/api/v1/me", route => route.fulfill({json:{id:"cuenta-ficticia"}}));
  let offline = true;
  await page.route("**/api/v1/years", route => offline ? route.abort() : route.fulfill({json:[]}));
  await page.goto("/");
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page.locator(".splash-cover")).toHaveCount(0);
  offline = false;
  await page.getByRole("button",{name:"Reintentar"}).click();
  await expect(page.getByRole("button",{name:"Crear primer año"})).toBeVisible();
  await page.getByRole("button",{name:"Crear primer año"}).click();
  await expect(page).toHaveTitle("Nuevo año · Vala");
  await expect(page.locator(".vala-splash")).toHaveCount(0);
});
