import { useEffect, useState } from "react";
import {
  api,
  HttpError,
  notebook,
  sendDraft,
  type Draft,
  type Board,
} from "./data";
export function Drafts({ user }: { user: string }) {
  const [rows, setRows] = useState<Draft[]>([]),
    [msg, setMsg] = useState("");
  const load = () =>
    notebook.drafts.where("user").equals(user).toArray().then(setRows);
  useEffect(() => {
    void load();
  }, [user]);
  async function retry(d: Draft) {
    try {
      await sendDraft(d.key, user);
      setMsg("Guardado en el diario.");
    } catch (e) {
      setMsg(
        e instanceof HttpError && e.status === 409
          ? "Hay otra versión. Puedes guardar tu borrador como una página independiente."
          : (e as Error).message,
      );
    } finally {
      await load();
    }
  }
  async function copy(d: Draft) {
    try {
      const path = d.path.split("/items/")[0];
      const board = await api<Board>(path, "GET", undefined, d.user);
      const item = {
        ...d,
        kind: d.kind || "page",
        version: 0,
        resetVersion: board.resetVersion,
        content: {
          ...d.content,
          title: (d.content.title || "Borrador") + " (copia)",
        },
      };
      await api(path + "/items/" + crypto.randomUUID(), "PUT", item, d.user);
      await notebook.drafts.delete(d.key);
      await load();
      setMsg("Copia guardada en el mes.");
    } catch (e) {
      setMsg((e as Error).message);
    }
  }
  return (
    <article className="sheet">
      <h1>Borradores locales</h1>
      {!rows.length && <p className="empty">No hay borradores locales.</p>}
      {rows.map((d) => (
        <section className="card" key={d.key}>
          <h2>{d.content.title || "Sin título"}</h2>
          {d.content.text && <p>{d.content.text}</p>}
          <details>
            <summary>Ver contenido completo</summary>
            <pre style={{ whiteSpace: "pre-wrap", overflowWrap: "anywhere" }}>
              {JSON.stringify(d.content, null, 2)}
            </pre>
          </details>
          <div className="row wrap">
            <button onClick={() => retry(d)}>Reintentar</button>
            <button className="light" onClick={() => copy(d)}>
              Guardar una copia
            </button>
          </div>
        </section>
      ))}
      <p role="status">{msg}</p>
    </article>
  );
}
