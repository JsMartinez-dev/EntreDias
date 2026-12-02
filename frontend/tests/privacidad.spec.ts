import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
test("aislamiento, recuperación de cuenta y medios de un escrito", async ({
  request,
  playwright,
}) => {
  const headers = { "X-Entre-Dias": "journal" },
    baseURL = process.env.TEST_URL || "http://127.0.0.1:8088";
  await request.post("/api/v1/login", {
    headers,
    data: { email: "lectora@example.test", password: "Solo-pruebas-2026" },
  });
  const years = await (await request.get("/api/v1/years")).json();
  const y = years[0],
    path = "/api/v1/boards/" + y + "/1";
  const board = await (await request.get(path)).json();
  const img = board.items.find((i: any) => i.kind === "photo").content.image;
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
