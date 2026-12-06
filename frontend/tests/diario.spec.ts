import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
test("diario privado, tablero, módulos y recuperación", async ({
  page,
  request,
  context,
}) => {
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
    await page.getByRole("button", { name: "Crear cuenta", exact: true }).click();
    await expect(page.locator("form input")).toHaveCount(3);
    await page.getByLabel("Nombre", { exact: true }).fill("Valentina");
    await page.getByLabel("Correo", { exact: true }).fill(email);
    await page.getByLabel("Contraseña", { exact: true }).fill(password);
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
  const headers = { "X-Entre-Dias": "journal" };
  const board = "/api/v1/boards/" + year + "/1";
  const legacy = await page.request.put(board + "/items/" + randomUUID(), {
    headers,
    data: {kind:"entry",version:0,content:{title:"Un escrito anterior",blocks:[
      {type:"paragraph",content:"Un recuerdo que quiero conservar."},
    ]}},
  });
  expect(legacy.ok()).toBeTruthy();
  await page.getByRole("button", { name: "Diario", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Mi diario" })).toBeVisible();
  const diary = page.locator(".tiptap[contenteditable=true]");
  await expect(diary).toContainText("Un escrito anterior");
  await expect(diary).toContainText("Un recuerdo que quiero conservar.");
  // A failed local write must keep the editor open, including on an explicit close.
  await page.evaluate(() => {
    const put = IDBObjectStore.prototype.put;
    IDBObjectStore.prototype.put = function (...args) {
      if (this.name === "drafts") {
        IDBObjectStore.prototype.put = put;
        throw new DOMException("Storage full", "QuotaExceededError");
      }
      return put.apply(this, args);
    };
  });
  await diary.fill("Cambio local");
  await expect(page.getByRole("status")).toContainText("No se pudo guardar");
  await page.getByRole("button", { name: "Volver", exact: true }).click();
  await expect(diary).toContainText("Cambio local");
  await diary.fill("Así empezó el paseo.");
  await expect(page.getByRole("status")).toHaveText("Guardado");
  await context.setOffline(true);
  await diary.fill("Un paseo por el río");
  await expect(page.getByRole("status")).toContainText("este dispositivo");
  await context.setOffline(false);
  await expect(page.getByRole("status")).toHaveText("Guardado");
  await page.reload();
  await expect(diary).toContainText("Un paseo por el río");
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
      ...(["photo","memory"].includes(kind) ? { image: picture } : {}),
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
  await page.goto("/#/" + year + "/1/memory");
  await page.getByRole("button", { name: "Ampliar foto 1 de 1" }).click();
  await expect(page.getByRole("dialog")).toBeVisible();
  await page.keyboard.press("Escape");
  await page.getByRole("button", { name: "Añadir recuerdo" }).click();
  await expect(page.getByLabel("Título")).toHaveCount(0);
  await expect(page.getByLabel("Notas")).toHaveCount(0);
  await page.getByLabel("Fecha").fill(year + "-01-05");
  await page.getByLabel("Fotografía", {exact:true}).setInputFiles({name:"otro.png",mimeType:"image/png",buffer:png});
  await page.getByRole("button", { name: "Listo" }).click();
  await expect(page.locator(".memory-grid li")).toHaveCount(2);
  await expect(page.getByRole("button", { name: "Ampliar foto 2 de 2" })).toBeVisible();
  await page.getByRole("button", { name: "Ampliar foto 1 de 2" }).click();
  const viewer = page.getByRole("dialog");
  await viewer.getByRole("button", { name: "Foto siguiente" }).click();
  await expect(viewer.getByText("2 / 2")).toBeVisible();
  await page.keyboard.press("Escape");
  await page.getByRole("button", { name: "Volver al mes" }).click();
  await page.getByLabel("Reflexión del mes").fill("Un mes tranquilo");
  await page.getByRole("button", { name: "Guardar reflexión" }).click();
  await expect.poll(async () => (await (await page.request.get(board)).json()).content.reflectionText).toBe("Un mes tranquilo");
  await page.reload();
  await expect(page.getByLabel("Reflexión del mes")).toHaveValue("Un mes tranquilo");
  page.once("dialog", d => d.accept());
  await page.getByRole("button", { name: "Eliminar contenido del mes" }).click();
  await expect.poll(async () => (await (await page.request.get(board)).json()).content).toEqual({});
  await expect(page.getByRole("heading",{name:"Enero, " + year})).toBeVisible();
  await page.getByRole("button",{name:"Diario",exact:true}).click();
  await expect(diary).toHaveText("");
  expect((await request.get(board)).status()).toBe(401);
  expect(errors).toEqual([]);
  const secondTab = await context.newPage();
  await secondTab.goto("/");
  await expect(secondTab.getByRole("button", { name: "Cerrar sesión" })).toBeVisible();
  await page.getByRole("button", { name: "Cerrar sesión" }).click();
  await expect(secondTab.getByRole("heading", { name: "Iniciar sesión" })).toBeVisible();
  await expect(secondTab.getByRole("button", { name: "Cerrar sesión" })).toHaveCount(0);
});
