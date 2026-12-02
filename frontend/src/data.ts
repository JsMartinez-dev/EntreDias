import Dexie, { type Table } from "dexie";
export type Kind =
  | "entry"
  | "memory"
  | "photo"
  | "track"
  | "favorite"
  | "learning"
  | "goal"
  | "page";
export type Content = {
  title?: string;
  text?: string;
  date?: string;
  url?: string;
  image?: string;
  blocks?: any[];
  done?: boolean;
  category?: string;
  quote?: string;
};
export type Item = {
  id: string;
  kind: Kind;
  version: number;
  content: Content;
};
export type Board = { version: number; content: Content; items: Item[] };
export const names: Record<Kind, string> = {
  entry: "Escritos",
  memory: "Recuerdos",
  photo: "Fotografías",
  track: "Mi playlist",
  favorite: "Favoritos",
  learning: "Aprendizajes",
  goal: "Intenciones",
  page: "Páginas personales",
};
export const months = Array.from({ length: 12 }, (_, i) =>
  new Intl.DateTimeFormat("es-CO", { month: "long" }).format(
    new Date(2026, i, 1),
  ),
).map((s) => s[0].toUpperCase() + s.slice(1));
export class HttpError extends Error {
  constructor(public status: number) {
    super(
      (
        {
          401: "Inicia sesión para continuar.",
          403: "Revisa el código de acceso.",
          404: "Este contenido ya no está disponible.",
          409: "El contenido cambió en otra sesión.",
          413: "El archivo o la cuota supera el límite.",
          415: "Este formato de archivo no es compatible.",
          422: "Revisa los datos introducidos.",
          429: "Demasiados intentos. Vuelve en diez minutos.",
        } as Record<number, string>
      )[status] || "No se pudo completar la operación.",
    );
  }
}
export let expectedOwner = "";
export function setOwner(id: string) {
  expectedOwner = id;
}
export async function api<T = any>(
  path: string,
  method = "GET",
  data?: unknown,
): Promise<T> {
  const upload = data instanceof FormData;
  const res = await fetch("/api/v1" + path, {
    method,
    headers: {
      "X-Entre-Dias": "journal",
      ...(expectedOwner ? { "X-Journal-Owner": expectedOwner } : {}),
      ...(!upload && data ? { "Content-Type": "application/json" } : {}),
    },
    body: data ? (upload ? data : JSON.stringify(data)) : undefined,
  });
  if (!res.ok) throw new HttpError(res.status);
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}
export async function upload(file: File) {
  const form = new FormData();
  form.append("file", file);
  return (await api("/media", "POST", form)).url as string;
}
export const localDate = () =>
  new Intl.DateTimeFormat("sv-SE", { timeZone: "America/Bogota" }).format(
    new Date(),
  );
export type Draft = {
  key: string;
  user: string;
  path: string;
  kind?: Kind;
  version: number;
  content: Content;
  token: string;
};
class Notebook extends Dexie {
  drafts!: Table<Draft, string>;
  constructor() {
    super("entre-dias-drafts");
    this.version(1).stores({ drafts: "key,user" });
  }
}
export const notebook = new Notebook();
let pending: Promise<unknown> = Promise.resolve();
export function serial<T>(fn: () => Promise<T>): Promise<T> {
  const task = pending.then(fn, fn);
  pending = task.catch(() => {});
  return task;
}
export async function sendDraft(key: string, user: string) {
  return navigator.locks.request("entre-dias:" + key, async () => {
    const d = await notebook.drafts.get(key);
    if (!d || d.user !== user) return;
    if (user !== expectedOwner) throw new HttpError(401);
    let version: number;
    try {
      version = await api(d.path, "PUT", d);
    } catch (e) {
      if (!(e instanceof HttpError) || e.status !== 409) throw e;
      const boardPath = d.path.split("/items/")[0],
        board: Board = await api(boardPath);
      const current = d.kind
        ? board.items.find((i) => d.path.endsWith("/" + i.id))
        : board;
      if (
        !current ||
        JSON.stringify(sort(current.content)) !==
          JSON.stringify(sort(d.content))
      )
        throw e;
      version = current.version;
    }
    await notebook.transaction("rw", notebook.drafts, async () => {
      const latest = await notebook.drafts.get(key);
      if (latest?.token === d.token) await notebook.drafts.delete(key);
      else if (latest) await notebook.drafts.update(key, { version });
    });
    return version;
  });
}
export async function flush(user: string) {
  const failures = await Promise.allSettled(
    (await notebook.drafts.where("user").equals(user).primaryKeys()).map((k) =>
      sendDraft(k, user),
    ),
  );
  const failed = failures.find((f) => f.status === "rejected");
  if (failed?.status === "rejected") throw failed.reason;
}
function sort(value: any): any {
  return Array.isArray(value)
    ? value.map(sort)
    : value && typeof value === "object"
      ? Object.fromEntries(
          Object.keys(value)
            .sort()
            .map((k) => [k, sort(value[k])]),
        )
      : value;
}
