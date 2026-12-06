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
export const monthFields = {
  title: "Título", text: "Descripción", quote: "Frase del mes", image: "Portada",
  polaroidImage: "Foto pegada", reflectionImage: "Foto de la reflexión",
  blocks: "Mi diario", reflectionText: "Así se sintió este mes",
} as const;
export type MonthField = keyof typeof monthFields;
export type Content = {
  polaroidImage?: string;
  reflectionImage?: string;
  reflectionText?: string;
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
export type Board = { version: number; resetVersion?: number; content: Content; items: Item[] };
export const names: Record<Kind, string> = {
  entry: "Mi diario",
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
  constructor(public status: number, code?: string) {
    super(
      ({
        AUDIO_PROCESSING_BUSY: "Hay otras canciones procesándose. Inténtalo en unos segundos.",
        AUDIO_PROCESSING_TIMEOUT: "La optimización del audio tardó demasiado. Intenta con un archivo más corto.",
        AUDIO_PROCESSING_UNAVAILABLE: "La optimización del audio no está disponible en este momento.",
        AUDIO_PROCESSING_FAILED: "No se pudo procesar este audio. Comprueba que el archivo se reproduce correctamente.",
      } as Record<string,string>)[code ?? ""] ||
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
export const sessionChannel = typeof BroadcastChannel === "undefined"
  ? null : new BroadcastChannel("entre-dias-session");
export function setOwner(id: string) {
  expectedOwner = id;
}
export async function api<T = any>(
  path: string,
  method = "GET",
  data?: unknown,
  owner = expectedOwner,
  signal?: AbortSignal,
): Promise<T> {
  const upload = data instanceof FormData;
  const publicPath = ["/register", "/login", "/recover", "/health", "/me"].includes(path);
  if (owner !== expectedOwner || (!publicPath && !owner)) throw new HttpError(401);
  const res = await fetch("/api/v1" + path, {
    signal,
    method,
    headers: {
      "X-Entre-Dias": "journal",
      ...(owner ? { "X-Journal-Owner": owner } : {}),
      ...(!upload && data ? { "Content-Type": "application/json" } : {}),
    },
    body: data ? (upload ? data : JSON.stringify(data)) : undefined,
  });
  if (owner && owner !== expectedOwner) throw new HttpError(401);
  if (!res.ok) {
    if (res.status === 401 && owner) window.dispatchEvent(new Event("journal-session-ended"));
    const problem = await res.json().catch(() => null);
    throw new HttpError(res.status, problem?.code);
  }
  const text = await res.text();
  if (owner !== expectedOwner) throw new HttpError(401);
  if (method === "POST" && ["/login", "/register", "/logout"].includes(path)) {
    sessionChannel?.postMessage("changed");
  }
  return (text ? JSON.parse(text) : undefined) as T;
}
export async function upload(file: File, audio = false) {
  const form = new FormData();
  form.append("file", file);
  if (audio) {
    const player = document.createElement("audio");
    if (!player.canPlayType('audio/ogg; codecs="opus"') &&
        player.canPlayType('audio/mp4; codecs="mp4a.40.2"')) form.append("audioFormat", "aac");
  }
  return (await api("/media", "POST", form)).url as string;
}
export const localDate = () =>
  new Intl.DateTimeFormat("sv-SE", { timeZone: "America/Bogota" }).format(
    new Date(),
  );
export type Draft = {
  field?: MonthField;
  original?: Content[MonthField];
  resetVersion?: number;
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
      if (d.field) {
        const board = await api<Board>(d.path, "GET", undefined, user);
        if ((board.resetVersion ?? 0) !== (d.resetVersion ?? 0)) throw new HttpError(409);
        const value = d.content[d.field];
        if (sameContent(board.content[d.field], value)) version = board.version;
        else {
          if (board.version !== d.version && !sameContent(board.content[d.field], d.original)) throw new HttpError(409);
          version = await api(d.path, "PUT", {
            version: board.version, resetVersion: d.resetVersion, content: {...board.content, [d.field]: value},
          }, user);
        }
      } else version = await api(d.path, "PUT", d, user);
    } catch (e) {
      if (!(e instanceof HttpError) || e.status !== 409) throw e;
      const boardPath = d.path.split("/items/")[0],
        board: Board = await api(boardPath, "GET", undefined, user);
      const current = d.kind
        ? board.items.find((i) => d.path.endsWith("/" + i.id))
        : board;
      if (!current || (board.resetVersion ?? 0) !== (d.resetVersion ?? 0)
          || (d.field ? !sameContent(board.content[d.field], d.content[d.field])
                      : !sameContent(current.content, d.content))) throw e;
      version = current.version;
    }
    await notebook.transaction("rw", notebook.drafts, async () => {
      const latest = await notebook.drafts.get(key);
      if (latest?.token === d.token) await notebook.drafts.delete(key);
      else if (latest) await notebook.drafts.update(key, { version, original: d.field ? d.content[d.field] : undefined });
    });
    return version;
  });
}
function sameContent(a: unknown, b: unknown) {
  return JSON.stringify(sort(a)) === JSON.stringify(sort(b));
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
