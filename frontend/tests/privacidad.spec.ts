import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
test("aislamiento, recuperación de cuenta y medios de un escrito", async ({
  request,
  playwright,
}) => {
  const headers = { "X-Entre-Dias": "journal" },
    baseURL = process.env.TEST_URL || "http://127.0.0.1:8088";
  const owner = await request.post("/api/v1/register", {
    headers,
    data: { name: "Primera lectora", email: randomUUID() + "@example.test", password: "Solo-pruebas-2026" },
  });
  expect(owner.ok()).toBeTruthy();
  const y = 2030;
  expect((await request.post("/api/v1/years/" + y, { headers })).ok()).toBeTruthy();
  const path = "/api/v1/boards/" + y + "/1";
  const board = await (await request.get(path)).json();
  const photo = await request.post("/api/v1/media", { headers, multipart: { file: {
    name: "prueba.png", mimeType: "image/png",
    buffer: Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a8z8AAAAASUVORK5CYII=", "base64"),
  } } });
  expect(photo.ok()).toBeTruthy();
  const img = (await photo.json()).url;
  const other = await playwright.request.newContext({ baseURL });
  const email = randomUUID() + "@example.test",
    password = "Otra-prueba-2026";
  const registered = await other.post("/api/v1/register", {
    headers,
    data: { name: "Otra lectora", email, password },
  });
  expect(registered.ok()).toBeTruthy();
  const { recovery, id } = await registered.json();
  const duplicate = await other.post("/api/v1/register", {
    headers,
    data: { name: "Otra lectora", email: email.toUpperCase(), password },
  });
  expect(duplicate.status()).toBe(409);
  expect((await other.get(img)).status()).toBe(404);
  expect((await other.get(path)).status()).toBe(404);
  expect(
    (
      await request.put(path, {
        headers: { ...headers, "X-Journal-Owner": id },
        data: { version: board.version, content: { title: "prueba" } },
      })
    ).status(),
  ).toBe(401);
  await other.post("/api/v1/years/" + y, { headers });
  expect(
    (
      await other.put(path, {
        headers,
        data: { version: 0, content: { image: img } },
      })
    ).status(),
  ).toBe(422);
  const blocks = [
    {
      type: "paragraph",
      content: [{ type: "text", text: "Antes", styles: {} }],
    },
    { type: "image", props: { url: img } },
    {
      type: "paragraph",
      content: [{ type: "text", text: "Después", styles: {} }],
    },
  ];
  const entry = randomUUID();
  expect(
    (
      await request.put(path + "/items/" + entry, {
        headers,
        data: {
          kind: "entry",
          version: 0,
          content: { title: "Con fotos", blocks },
        },
      })
    ).ok(),
  ).toBeTruthy();
  const refetched = await (await request.get(path)).json();
  expect(
    refetched.items.find((i: any) => i.id === entry).content.blocks,
  ).toEqual(blocks);
  const wav = Buffer.alloc(844);
  wav.write("RIFF");
  wav.writeUInt32LE(836, 4);
  wav.write("WAVEfmt ", 8);
  wav.writeUInt32LE(16, 16);
  wav.writeUInt16LE(1, 20);
  wav.writeUInt16LE(1, 22);
  wav.writeUInt32LE(8000, 24);
  wav.writeUInt32LE(8000, 28);
  wav.writeUInt16LE(1, 32);
  wav.writeUInt16LE(8, 34);
  wav.write("data", 36);
  wav.writeUInt32LE(800, 40);
  const media = await request.post("/api/v1/media", {
    headers,
    multipart: {
      file: { name: "prueba.wav", mimeType: "audio/wav", buffer: wav },
    },
  });
  expect(media.ok()).toBeTruthy();
  const { url } = await media.json();
  expect(
    (
      await request.put(path + "/items/" + randomUUID(), {
        headers,
        data: { kind: "track", version: 0, content: { title: "Audio", url } },
      })
    ).ok(),
  ).toBeTruthy();
  const range = await request.get(url, { headers: { Range: "bytes=44-144" } });
  expect(range.status()).toBe(206);
  expect((await range.body()).length).toBe(101);
  const sharedId = path + "/items/" + entry;
  const item = { version: 0, kind: "entry", content: { title: "Mi propia ficha" } };
  expect((await other.put(sharedId, { headers, data: item })).status()).toBe(200);
  expect((await request.delete(path, { headers })).ok()).toBeTruthy();
  expect((await request.delete("/api/v1/items/" + entry, { headers })).status()).toBe(404);
  expect((await request.post("/api/v1/trash/boards/" + y + "/1", { headers })).ok()).toBeTruthy();
  expect((await (await request.get(path)).json()).items.find((i: any) => i.id === entry).content.blocks).toEqual(blocks);
  const invalid = await other.put(path, { headers, data: { content: { title: "Prueba" } } });
  expect(invalid.status()).toBe(422);
  expect((await invalid.json()).code).toBe("INVALID_INPUT");
  const recovered = await other.post("/api/v1/recover", {
    headers,
    data: { email, password: "Nueva-clave-2026", code: recovery },
  });
  expect(recovered.ok()).toBeTruthy();
  expect((await other.get("/api/v1/me")).status()).toBe(401);
  expect(
    (
      await other.post("/api/v1/recover", {
        headers,
        data: { email, password, code: recovery },
      })
    ).status(),
  ).toBe(403);
  await other.dispose();
});
