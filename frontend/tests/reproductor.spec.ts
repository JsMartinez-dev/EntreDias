import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

test("dos dispositivos abren el mismo mes y el audio continúa al navegar", async ({ page, browser, baseURL }) => {
  const headers = { "X-Entre-Dias": "journal" };
  const credentials = { email: randomUUID() + "@example.test", password: "Clave-audio-2026" };
  expect((await page.request.post("/api/v1/register", {
    headers, data: { ...credentials, name: "Prueba de audio" }
  })).ok()).toBeTruthy();
  expect((await page.request.post("/api/v1/years/2033", {headers})).ok()).toBeTruthy();

  // Un WAV PCM con ocho segundos de silencio permite comprobar decodificación y búsqueda.
  const wav = Buffer.alloc(44 + 64000, 128);
  wav.write("RIFF",0); wav.writeUInt32LE(wav.length - 8,4); wav.write("WAVEfmt ",8);
  wav.writeUInt32LE(16,16); wav.writeUInt16LE(1,20); wav.writeUInt16LE(1,22);
  wav.writeUInt32LE(8000,24); wav.writeUInt32LE(8000,28);
  wav.writeUInt16LE(1,32); wav.writeUInt16LE(8,34); wav.write("data",36); wav.writeUInt32LE(64000,40);
  const uploaded = await page.request.post("/api/v1/media", {
    headers, multipart: { file: { name:"silencio.wav", mimeType:"audio/wav", buffer:wav } }
  });
  expect(uploaded.ok()).toBeTruthy();
  const {url, type, originalSize, size} = await uploaded.json();
  expect(type).toBe("audio/ogg");
  expect(originalSize).toBe(wav.length);
  expect(size).toBeLessThan(originalSize);
  const prefix = await page.request.get(url, {headers:{Range:"bytes=0-3"}});
  expect(prefix.status()).toBe(206);
  expect((await prefix.body()).toString("ascii")).toBe("OggS");
  const content = {title:"Pista de prueba",url};
  expect((await page.request.put("/api/v1/boards/2033/1/items/"+randomUUID(),{
    headers, data:{version:0,kind:"track",content}
  })).ok()).toBeTruthy();

  const mobile = await browser.newContext({baseURL, viewport:{width:390,height:844}, hasTouch:true});
  try {
    expect((await mobile.request.post("/api/v1/login",{headers,data:credentials})).ok()).toBeTruthy();
    const other = await mobile.newPage();
    await other.goto("/#/2033/1/track");
    await expect(other.getByRole("button",{name:"Pista de prueba",exact:true})).toBeVisible();
    await page.bringToFront();
    await page.goto("/#/2033/1");
    await page.getByRole("button",{name:"Reproducir",exact:true}).click();
    const audio = page.locator(".player audio");
    await expect.poll(() => audio.evaluate((el:HTMLAudioElement) => el.currentTime), {timeout:20000}).toBeGreaterThan(0);
    await audio.evaluate((el:HTMLAudioElement) => { el.currentTime = 2; });
    await page.getByRole("button",{name:"Mi vida",exact:true}).click();
    await expect.poll(() => audio.evaluate((el:HTMLAudioElement) => el.currentTime)).toBeGreaterThan(2);
    await page.getByRole("button",{name:"Cerrar sesión",exact:true}).click();
    await expect(audio).toHaveCount(0);
    expect((await mobile.request.get("/api/v1/me")).ok()).toBeTruthy();
  } finally { await mobile.close(); }
});
