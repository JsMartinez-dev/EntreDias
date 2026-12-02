import { useState } from "react";
import {
  BookOpen,
  Camera,
  Heart,
  Music2,
  Images,
  Leaf,
  Target,
  FileText,
  ArrowUpRight,
  Plus,
  PenLine,
  Sparkles,
  Trash2,
  Play,
} from "lucide-react";
import { api, names, months, type Kind, type Board, type Item } from "./data";
import { Compose } from "./Compose";
import { useNavigate } from "react-router-dom";
export const icons = {
  entry: BookOpen,
  photo: Images,
  memory: Camera,
  track: Music2,
  favorite: Heart,
  learning: Leaf,
  goal: Target,
  page: FileText,
};
const order: Kind[] = [
  "favorite",
  "memory",
  "entry",
  "learning",
  "goal",
  "photo",
  "track",
];
function images(items: Item[]) {
  const result = new Set<string>();
  function walk(node: any) {
    if (node.type === "image" && node.props?.url?.startsWith("/api/v1/media/"))
      result.add(node.props.url);
    node.children?.forEach(walk);
  }
  items.forEach((i) => i.content.blocks?.forEach(walk));
  return [...result];
}
export function Month({
  user,
  y,
  m,
  section,
  id,
  board,
  reload,
  play,
  notify,
}: {
  user: string;
  y: number;
  m: number;
  section?: string;
  id?: string;
  board: Board;
  reload: () => void;
  play: (t: Item[], i: number) => void;
  notify: (s: string) => void;
}) {
  const go = useNavigate();
  const base = "/" + y + "/" + m,
    server = "/boards" + base,
    items = board.items;
  const [quick, setQuick] = useState(false);
  const list = (k: Kind) => items.filter((i) => i.kind === k);
  const visit = (s: string) => go(base + "/" + s);
  const open = (i: Item) => visit(i.kind + "/" + i.id);
  const newItem = (k: Kind) => visit(k + "/" + crypto.randomUUID());
  const month = months[m - 1],
    title = board.content.title || month + ", " + y;
  const kind = section as Kind,
    edit = section === "edit",
    isKind = Object.hasOwn(names, section || "");
  const current = items.find((i) => i.id === id && i.kind === kind);
  const destroy = async (i?: Item) => {
    if (
      !confirm(
        "¿Enviar " +
          (i?.content.title || "este contenido") +
          " a la papelera por siete días?",
      )
    )
      return;
    try {
      await api(i ? "/items/" + i.id : server, "DELETE");
      if (i) reload();
      else go("/" + y);
    } catch (e) {
      notify((e as Error).message);
    }
  };
  if (edit || (isKind && id))
    return (
      <Compose
        key={base + section + id}
        user={user}
        month={String(y).padStart(4, "0") + "-" + String(m).padStart(2, "0")}
        path={edit ? server : server + "/items/" + id}
        kind={edit ? undefined : kind}
        version={edit ? board.version : current?.version || 0}
        initial={edit ? board.content : current?.content || {}}
        pictures={images(items)}
        back={() => {
          reload();
          go(edit ? base : base + "/" + kind);
        }}
      />
    );
  const tile = (k: Kind) => {
    const Icon = icons[k];
    return (
      <button key={k} className="tile" onClick={() => visit(k)}>
        <Icon />
        {names[k]}
      </button>
    );
  };
  const prev = (k: Kind, empty: string) =>
    list(k).length ? (
      <ul>
        {list(k)
          .slice(0, 3)
          .map((i) => (
            <li key={i.id}>
              <button className="plain" onClick={() => open(i)}>
                {i.kind === "goal" ? (i.content.done ? "☑ " : "☐ ") : ""}
                {i.content.title || "Sin título"}
              </button>
            </li>
          ))}
      </ul>
    ) : (
      <button className="plain muted" onClick={() => newItem(k)}>
        {empty} +
      </button>
    );
  if (section === "summary")
    return (
      <article className="sheet">
        <button className="plain" onClick={() => go(base)}>
          ← Volver al mes
        </button>
        <h1>Así se sintió {month.toLowerCase()}</h1>
        <p>{board.content.quote}</p>
        <div className="stats">
          {Object.entries(names).map(([k, label]) => (
            <div key={k}>
              <strong>{list(k as Kind).length}</strong>
              {label}
            </div>
          ))}
        </div>
        <p>
          {list("goal").filter((i) => i.content.done).length} de{" "}
          {list("goal").length} intenciones cumplidas.
        </p>
        {(["memory", "learning", "favorite"] as Kind[]).map((k) => (
          <section key={k}>
            <h2>{names[k]}</h2>
            {prev(k, "Añadir")}
          </section>
        ))}
      </article>
    );
  if (isKind)
    return (
      <article className="sheet">
        <button className="plain" onClick={() => go(base)}>
          ← Volver al mes
        </button>
        <div className="row">
          <h1>{names[kind]}</h1>
          <button onClick={() => newItem(kind)}>
            <Plus /> Añadir
          </button>
        </div>
        <p>
          {month} · {y}
        </p>
        {list(kind).length === 0 && (
          <p className="empty">Todavía no hay contenido en esta sección.</p>
        )}
        <div className="entries">
          {list(kind).map((i, index) => (
            <article key={i.id} className="entry">
              {i.content.image && (
                <img
                  src={i.content.image}
                  alt={i.content.title || "Fotografía"}
                />
              )}
              <div>
                <small>
                  {i.content.date} {i.content.category}
                </small>
                <h2>
                  <button className="plain" onClick={() => open(i)}>
                    {i.content.done ? "✓ " : ""}
                    {i.content.title || "Sin título"}
                  </button>
                </h2>
                <p>{i.content.text}</p>
              </div>
              {kind === "track" && i.content.url && (
                <button
                  aria-label="Reproducir pista"
                  onClick={() => play(list(kind), index)}
                >
                  <Play />
                </button>
              )}
              <button
                className="plain"
                aria-label="Enviar a la papelera"
                onClick={() => destroy(i)}
              >
                <Trash2 />
              </button>
            </article>
          ))}
        </div>
      </article>
    );
  return (
    <>
      <div
        className="cover"
        style={{
          backgroundImage:
            'url("' + (board.content.image || "/art/agua.jpg") + '")',
        }}
      >
        <button className="light" onClick={() => visit("edit")}>
          <PenLine /> Editar portada
        </button>
      </div>
      <div className="titlebar">
        <img src="/art/lirio.jpg" alt="" />
        <div>
          <h1>{title}</h1>
          <p>{board.content.text || "Mi diario de vida"}</p>
        </div>
      </div>
      <div className="dashboard">
        <aside className="keepsakes">
          <div className="polaroid">
            <img
              alt={
                list("photo").length ? "Foto destacada" : "Atardecer en el mar"
              }
              src={
                list("photo").find((i) => i.content.image)?.content.image ||
                "/art/mar.jpg"
              }
            />
            <span>♡</span>
          </div>
          <section className="card">
            <h2>
              <Target /> Intenciones del mes
            </h2>
            {prev("goal", "Añadir intención")}
          </section>
        </aside>
        <div className="maincol">
          <div className="duo">
            <section className="card playlist">
              <Music2 />
              <div>
                <h2>Mi playlist de {month.toLowerCase()}</h2>
                {list("track").length ? (
                  <button
                    className="plain"
                    onClick={() => play(list("track"), 0)}
                  >
                    <Play /> Escuchar
                  </button>
                ) : (
                  <button className="plain" onClick={() => newItem("track")}>
                    Añadir canción +
                  </button>
                )}
              </div>
            </section>
            <button className="note" onClick={() => visit("edit")}>
              {board.content.quote || "Añadir una frase al mes"}
              <img src="/art/flor.jpg" alt="" />
            </button>
          </div>
          <div className="tiles">
            {order.map(tile)}
            <button className="tile" onClick={() => visit("summary")}>
              <Sparkles />
              Resumen
            </button>
          </div>
          <div className="duo">
            <section className="card">
              <h2>
                <PenLine /> Escritos recientes
              </h2>
              {prev("entry", "Escribir en mi diario")}
            </section>
            <section className="card">
              <h2>
                <Camera /> Recuerdos destacados
              </h2>
              {prev("memory", "Guardar un recuerdo")}
            </section>
          </div>
          <section className="card">
            <div className="row">
              <h2>
                <Images /> Fotografías del mes
              </h2>
              <button
                className="plain"
                aria-label="Abrir fotografías"
                onClick={() => visit("photo")}
              >
                <ArrowUpRight />
              </button>
            </div>
            <div className="thumbs">
              {list("photo")
                .filter((i) => i.content.image)
                .slice(0, 4)
                .map((i) => (
                  <button key={i.id} onClick={() => open(i)}>
                    <img
                      src={i.content.image}
                      alt={i.content.title || "Fotografía"}
                    />
                  </button>
                ))}
            </div>
            {!list("photo").length && (
              <button className="plain muted" onClick={() => newItem("photo")}>
                Elegir una fotografía +
              </button>
            )}
          </section>
          <div className="row wrap">
            {list("page").map((i) => (
              <button className="light" key={i.id} onClick={() => open(i)}>
                <FileText />
                {i.content.title || "Página personal"}
              </button>
            ))}
            <button className="light" onClick={() => newItem("page")}>
              + Página personal
            </button>
          </div>
          <div className="row wrap">
            <button onClick={() => setQuick(!quick)}>
              <Plus /> Añadir contenido
            </button>
            <button className="plain" onClick={() => destroy()}>
              Enviar mes a papelera
            </button>
          </div>
          {quick && (
            <div className="tiles">
              {([...order, "page"] as Kind[]).map((k) => (
                <button className="light" key={k} onClick={() => newItem(k)}>
                  {names[k]}
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </>
  );
}
