import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
test("diario privado, tablero, módulos y recuperación", async ({
  page,
  request,
  context,
}) => {
  const code = process.env.TEST_INVITE;
  if (!code)
    throw Error("Configura TEST_INVITE para una instancia de prueba aislada.");
  const email = "lectora@example.test",
    password = "Solo-pruebas-2026";
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.goto("/");
  const login = await page.request.post("/api/v1/login", {
    headers: { "X-Entre-Dias": "journal" },
    data: { email, password },
  });
  if (!login.ok()) {
    await page.getByRole("button", { name: "Tengo una invitación" }).click();
    await page.getByLabel("Correo", { exact: true }).fill(email);
    await page.getByLabel("Contraseña", { exact: true }).fill(password);
    await page.getByLabel("Invitación", { exact: true }).fill(code);
    await page.getByRole("button", { name: "Crear mi cuenta" }).click();
    await page.getByRole("button", { name: "Ya la guardé" }).click();
  } else await page.reload();
  await expect(page.getByRole("button", { name: "Añadir año" })).toBeVisible();
  const years = (await (
    await page.request.get("/api/v1/years")
  ).json()) as number[];
  const year = Math.max(2029, ...years) + 1;
  await page.getByRole("button", { name: "Añadir año" }).click();
  await page.getByLabel("Año", { exact: true }).fill(String(year));
  await page.getByRole("button", { name: "Crear año" }).click();
  await expect(page.locator(".yeargrid button")).toHaveCount(12);
  await page.locator(".yeargrid button").first().click();
  await expect(
    page.getByRole("heading", { name: "Enero, " + year }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Escritos", exact: true }).click();
  await page.getByRole("button", { name: "Añadir", exact: true }).click();
  await page.getByLabel("Título", { exact: true }).fill("Un paseo");
  await page
    .locator(".tiptap[contenteditable=true]")
    .fill("Así empezó el paseo.");
  await expect(page.getByRole("status")).toHaveText("Guardado");
  await context.setOffline(true);
  await page.getByLabel("Título", { exact: true }).fill("Un paseo por el río");
  await expect(page.getByRole("status")).toContainText("este dispositivo");
  await context.setOffline(false);
  await expect(page.getByRole("status")).toHaveText("Guardado");
  await page.getByRole("button", { name: "Listo", exact: true }).click();
  await page.getByRole("button", { name: "Un paseo por el río" }).click();
  await expect(page.locator(".tiptap")).toContainText("Así empezó el paseo.");
  await page.getByRole("button", { name: "Listo", exact: true }).click();
  page.once("dialog", (d) => d.accept());
  await page.getByRole("button", { name: "Enviar a la papelera" }).click();
  await page.getByRole("button", { name: "Papelera", exact: true }).click();
  await page.getByRole("button", { name: "Restaurar" }).first().click();
  const headers = { "X-Entre-Dias": "journal" };
  const board = "/api/v1/boards/" + year + "/1";
  const png = Buffer.from(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a8z8AAAAASUVORK5CYII=",
    "base64",
  );
  const upload = await page.request.post("/api/v1/media", {
    headers,
    multipart: {
      file: { name: "río.png", mimeType: "image/png", buffer: png },
    },
  });
  expect(upload.ok()).toBeTruthy();
  const picture = (await upload.json()).url;
  expect((await request.get(picture)).status()).toBe(401);
  expect(
    (
      await page.request.get(picture, { headers: { Range: "bytes=0-9" } })
    ).status(),
  ).toBe(206);
  for (const kind of [
    "photo",
    "memory",
    "track",
    "favorite",
    "learning",
    "goal",
    "page",
  ]) {
    const content = {
      title: kind + " de enero",
      ...(kind === "photo" ? { image: picture } : {}),
      ...(kind === "goal" ? { done: true } : {}),
    };
    const url = board + "/items/" + randomUUID();
    expect(
      (
        await page.request.put(url, {
          headers,
          data: { kind, version: 0, content },
        })
      ).status(),
    ).toBe(200);
    expect(
      (
        await page.request.put(url, {
          headers,
          data: { kind, version: 0, content },
        })
      ).status(),
    ).toBe(409);
  }
  await page.goto("/#/" + year + "/1/summary");
  await expect(
    page.getByRole("heading", { name: "Así se sintió enero" }),
  ).toBeVisible();
  await expect(page.getByText("1 de 1 intenciones cumplidas.")).toBeVisible();
  expect((await request.get(board)).status()).toBe(401);
  expect(errors).toEqual([]);
});
