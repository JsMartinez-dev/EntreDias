import { expect, test } from "@playwright/test";
import type { Board } from "../src/data";

test("editar la frase y las dos fotos conserva el resto del mes", async ({page}) => {
  const board: Board = { version: 1, content: {title:"Mi febrero", quote:"Antes"}, items: [] };
  const keys = ["11111111-1111-4111-8111-111111111111", "22222222-2222-4222-8222-222222222222"];
  let uploads = 0;
  await page.route("**/api/v1/**", async route => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith("/me")) return route.fulfill({json:{id:"lectora"}});
    if (path.endsWith("/years")) return route.fulfill({json:[2026]});
    if (path.endsWith("/media")) return route.fulfill({json:{url:"/api/v1/media/" + keys[uploads++]}});
    if (path.includes("/media/")) return route.fulfill({path:"public/art/flor.jpg"});
    if (path.endsWith("/boards/2026/2")) {
      if (route.request().method() === "GET") return route.fulfill({json:board});
      const edit = route.request().postDataJSON();
      if (edit.version !== board.version) return route.fulfill({status:409});
      board.content = edit.content;
      return route.fulfill({json:++board.version});
    }
    return route.fulfill({json:[]});
  });
  await page.goto("/#/2026/2");
  await page.getByRole("button",{name:"“Antes”"}).click();
  await expect(page.getByLabel("Título",{exact:true})).toHaveCount(0);
  board.content.title = "Título de otra sesión";
  board.version++;
  await page.getByLabel("Frase del mes").fill("Después");
  await page.getByRole("button",{name:"Listo"}).click();
  await expect(page.getByRole("heading",{name:/Título de otra sesión/})).toBeVisible();
  await expect(page.getByRole("button",{name:"“Después”"})).toBeVisible();
  for (const action of ["Cambiar foto pegada", "Cambiar foto de la reflexión"]) {
    await page.getByRole("button",{name:action,exact:true}).click();
    await page.locator('input[type=file]').setInputFiles("public/art/flor.jpg");
    await expect(page.locator("img.preview")).toBeVisible();
    const photo = (await page.locator("img.preview").boundingBox())!;
    const done = (await page.getByRole("button",{name:"Listo"}).boundingBox())!;
    expect(done.y).toBeGreaterThan(photo.y + photo.height);
    expect(Math.abs(done.x + done.width / 2 - (photo.x + photo.width / 2))).toBeLessThan(2);
    await page.getByRole("button",{name:"Listo"}).click();
    await expect(page.getByRole("button",{name:"Editar título"})).toBeVisible();
  }
  await page.reload();
  await expect(page.locator(".polaroid img").first()).toHaveAttribute("src","/api/v1/media/" + keys[0]);
  await expect(page.locator(".reflection-photo img")).toHaveAttribute("src","/api/v1/media/" + keys[1]);
});
