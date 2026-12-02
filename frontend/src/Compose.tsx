import { coverFocusKey, readFocus } from "./coverFocus";
import { lazy, Suspense, useEffect, useRef, useState } from "react";
import {
  upload,
  sendDraft,
  notebook,
  localDate,
  HttpError,
  type Content,
  type Draft,
  type Kind,
} from "./data";
const Editor = lazy(() => import("./Editor"));
export function Compose({
  user,
  path,
  kind,
  version,
  initial,
  month,
  back,
  pictures,
}: {
  user: string;
  path: string;
  kind?: Kind;
  version: number;
  initial: Content;
  month: string;
  back: () => void;
  pictures: string[];
}) {
  const [key] = useState(() => user + path + ":" + crypto.randomUUID());
  const [data, setData] = useState<Content>({
    ...initial,
    ...(kind && !initial.date
      ? { date: localDate().startsWith(month) ? localDate() : month + "-01" }
      : {}),
  });
  const focusKey = coverFocusKey(user, path, data.image);
  const [focus, setFocus] = useState(() => readFocus(focusKey));
  useEffect(() => setFocus(readFocus(focusKey)), [focusKey]);
  function moveFocus(axis: number, value: number) {
    const next: [number, number] = [...focus];
    next[axis] = value;
    setFocus(next);
    try { localStorage.setItem(focusKey, JSON.stringify(next)); }
    catch { setStatus("No se pudo guardar el encuadre en este dispositivo."); }
  }
  const current = useRef(data),
    rev = useRef(version),
    timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const [status, setStatus] = useState(""),
    [loaded, setLoaded] = useState(false),
    [busy, setBusy] = useState(false);
  const localWrites = useRef<Promise<unknown>>(Promise.resolve());
  const save = async () => {
    await localWrites.current;
    try {
      const v = await sendDraft(key, user);
      if (v !== undefined) rev.current = v;
      setStatus("Guardado");
    } catch (e) {
      setStatus(
        e instanceof HttpError
          ? e.message + " Tu borrador sigue en este dispositivo."
          : "Borrador guardado en este dispositivo",
      );
    }
  };
  useEffect(() => {
    let live = true;
    notebook.drafts.get(key).then((d) => {
      if (live) {
        if (d) {
          rev.current = d.version;
          current.current = d.content;
          setData(d.content);
        }
        setLoaded(true);
      }
    });
    window.addEventListener("online", save);
    return () => {
      live = false;
      window.removeEventListener("online", save);
      clearTimeout(timer.current);
      void save();
    };
  }, [key]);
  function edit(delta: Content) {
    const value = { ...current.current, ...delta };
    current.current = value;
    setData(value);
    setStatus("Guardando…");
    localWrites.current = localWrites.current
      .then(() =>
        notebook.transaction("rw", notebook.drafts, async () => {
          const previous = await notebook.drafts.get(key);
          const d: Draft = {
            key,
            path,
            user,
            kind,
            version: previous?.version ?? rev.current,
            content: value,
            token: crypto.randomUUID(),
          };
          await notebook.drafts.put(d);
        }),
      )
      .catch(() => setStatus("No hay espacio para guardar el borrador"));
    clearTimeout(timer.current);
    timer.current = setTimeout(save, 650);
  }
  async function attach(file?: File) {
    if (!file) return;
    setBusy(true);
    try {
      const url = await upload(file);
      edit(
        kind === "track"
          ? { url, title: current.current.title || file.name }
          : { image: url },
      );
    } catch (e) {
      setStatus((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  async function close() {
    clearTimeout(timer.current);
    await save();
    back();
  }
  return (
    <article className="sheet">
      <header className="row">
        <button className="plain" onClick={close}>
          Volver
        </button>
        <small role="status">{status}</small>
      </header>
      {loaded && (
        <>
          <label>
            Título
            <input
              maxLength={500}
              value={data.title || ""}
              onChange={(e) => edit({ title: e.target.value })}
            />
          </label>
          {kind && (
            <label>
              Fecha
              <input
                type="date"
                value={data.date || ""}
                min={month + "-01"}
                max={
                  month +
                  "-" +
                  new Date(
                    Number(month.slice(0, 4)),
                    Number(month.slice(5)),
                    0,
                  ).getDate()
                }
                onChange={(e) => edit({ date: e.target.value })}
              />
            </label>
          )}
          {kind === "entry" || kind === "page" ? (
            <Suspense fallback={<p>Abriendo editor…</p>}>
              <Editor
                blocks={data.blocks}
                change={(blocks) => edit({ blocks })}
                onError={setStatus}
              />
            </Suspense>
          ) : (
            <label>
              {kind ? "Notas" : "Descripción"}
              <textarea
                value={data.text || ""}
                rows={4}
                onChange={(e) => edit({ text: e.target.value })}
              />
            </label>
          )}
          {!kind && (
            <label>
              Frase del mes
              <input
                value={data.quote || ""}
                onChange={(e) => edit({ quote: e.target.value })}
              />
            </label>
          )}
          {kind === "favorite" && (
            <label>
              Categoría
              <input
                placeholder="Libro, película, lugar…"
                value={data.category || ""}
                onChange={(e) => edit({ category: e.target.value })}
              />
            </label>
          )}
          {kind === "goal" && (
            <label className="check">
              <input
                type="checkbox"
                checked={!!data.done}
                onChange={(e) => edit({ done: e.target.checked })}
              />
              Intención cumplida
            </label>
          )}
          {(!kind ||
            ["track", "photo", "memory", "favorite"].includes(kind)) && (
            <label>
              {kind === "track"
                ? "Archivo de audio"
                : kind
                  ? "Fotografía"
                  : "Portada"}
              <input
                type="file"
                disabled={busy}
                accept={
                  kind === "track"
                    ? "audio/mpeg,audio/ogg,audio/wav"
                    : "image/jpeg,image/png,image/webp"
                }
                onChange={(e) => attach(e.target.files?.[0])}
              />
            </label>
          )}
          {kind === "photo" && pictures.length > 0 && (
            <fieldset>
              <legend>Elegir del diario</legend>
              <div className="thumbs">
                {pictures.map((url) => (
                  <button key={url} onClick={() => edit({ image: url })}>
                    <img src={url} alt="Seleccionar foto del diario" />
                  </button>
                ))}
              </div>
            </fieldset>
          )}
          {!kind && <fieldset className="focus-editor">
            <legend>Encuadre de la portada en este dispositivo</legend>
            <img src={data.image || "/art/agua.jpg"} alt="Vista previa del encuadre" style={{objectPosition: focus.join("% ") + "%"}} />
            {["Horizontal", "Vertical"].map((label, i) => <label key={label}>{label}
              <input type="range" min="0" max="100" value={focus[i]} onChange={e => moveFocus(i, Number(e.target.value))} />
            </label>)}
          </fieldset>}
          {kind && data.image && (
            <img
              className="preview"
              alt="Fotografía seleccionada"
              src={data.image}
            />
          )}
          {data.url && <audio controls src={data.url} />}
          <button onClick={close} disabled={busy}>
            Listo
          </button>
        </>
      )}
    </article>
  );
}
