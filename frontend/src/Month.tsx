import { useState } from "react";
import {
  BookOpen, Camera, Check, ChevronLeft, ChevronRight, Heart, Image as ImageIcon,
  Pencil, Play, Sparkles, Sprout, Target, Trash2,
} from "lucide-react";
import { api, months, names, notebook, sendDraft, serial, type Content, type Kind, type Board, type Item } from "./data";
import { Compose } from "./Compose";
import { coverFocusKey, readFocus } from "./coverFocus";
import Magnet from "./Magnet";
import { Playlist, type Playback } from "./Playlist";
import { useNavigate } from "react-router-dom";

const shortcuts = [
  ["favorite", "Favoritos", Heart], ["memory", "Recuerdos", Camera],
  ["entry", "Diario", BookOpen], ["learning", "Aprendizajes", Sprout],
  ["goal", "Objetivos", Target], ["summary", "Resumen", Sparkles],
] as const;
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
  player,
  years,
  notify,
}: {
  user: string;
  y: number;
  m: number;
  section?: string;
  id?: string;
  board: Board;
  reload: () => void;
  player: Playback;
  years: number[];
  notify: (s: string) => void;
}) {
  const go = useNavigate();
  const base = "/" + y + "/" + m,
    server = "/boards" + base,
    items = board.items;
  const [quick, setQuick] = useState(false);
  const [saving, setSaving] = useState(false);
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
        {empty}
      </button>
    );
  if (section === "summary")
    return (
      <article className="sheet">
        <button className="plain" onClick={() => go(base)}>
          Volver al mes
        </button>
        <h1>Así se sintió {month.toLowerCase()}</h1>
        {board.content.quote && <p>{board.content.quote}</p>}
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
        {([
          ["memory", "Guardar un recuerdo"],
          ["learning", "Añadir aprendizaje"],
          ["favorite", "Añadir favorito"],
        ] as const).map(([k, action]) => (
          <section key={k}>
            <h2>{names[k]}</h2>
            {prev(k, action)}
          </section>
        ))}
      </article>
    );
  if (isKind)
    return (
      <article className="sheet">
        <button className="plain" onClick={() => go(base)}>
          Volver al mes
        </button>
        <div className="row">
          <h1>{names[kind]}</h1>
          <button onClick={() => newItem(kind)}>
            Añadir
          </button>
        </div>
        {list(kind).length === 0 && (
          <p className="empty">Esta sección está vacía.</p>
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
                {(i.content.date || i.content.category) && (
                  <small>
                    {i.content.date} {i.content.category}
                  </small>
                )}
                <h2>
                  <button className="plain" onClick={() => open(i)}>
                    {i.content.done ? "✓ " : ""}
                    {i.content.title || "Sin título"}
                  </button>
                </h2>
                {i.content.text && <p>{i.content.text}</p>}
              </div>
              {kind === "track" && i.content.url && (
                <button
                  aria-label="Reproducir pista"
                  onClick={() => player.play(list(kind), index)}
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
  const photos = list("photo").filter(i => i.content.image);
  const gallery = photos.length > 3 ? photos.slice(1,4) : photos;
  const coverFocus = readFocus(coverFocusKey(user, server, board.content.image));
  const playlistName = "Mi playlist de " + month.toLowerCase();
  const favorite = list("favorite").find(i => i.content.category === "Playlist" && i.content.title === playlistName);
  const passage = list("memory").find(i => i.content.text?.trim()) || list("learning").find(i => i.content.text?.trim());
  const adjacent = (offset: number) => {
    const target = m + offset;
    if (target >= 1 && target <= 12) return "/" + y + "/" + target;
    const yearIndex = [...years].sort((a,b) => a-b);
    const next = yearIndex[yearIndex.indexOf(y) + offset];
    return next ? "/" + next + "/" + (offset < 0 ? 12 : 1) : undefined;
  };
  async function saveItem(kind: Kind, content: Content, item?: Item) {
    if (saving) return;
    setSaving(true);
    const path = server + "/items/" + (item?.id || crypto.randomUUID());
    const token = crypto.randomUUID(), key = user + path + ":" + token;
    try {
      await notebook.drafts.put({key, user, path, token, kind, content, version: item?.version || 0});
      await serial(() => sendDraft(key,user));
      reload();
    } catch (error) {
      notify(error instanceof Error ? error.message : "No se pudo guardar el cambio.");
    } finally { setSaving(false); }
  }
  return (
    <>
      <div className="cover month-cover">
        <img src={board.content.image || "/art/agua.jpg"} alt="" style={{objectPosition: coverFocus.join("% ") + "%"}} />
        <button className="light" onClick={() => visit("edit")}><ImageIcon />Cambiar portada</button>
      </div>
      <div className="titlebar">
        <img src="/art/lirio.jpg" alt="" />
        <div className="month-title">
          <h1>{title}</h1>
          <button className="dedication" onClick={() => visit("edit")}>{board.content.text || "Añadir una descripción"} <Heart /></button>
        </div>
        <div className="month-switch" aria-label="Navegación mensual">
          <button className="icon" aria-label="Mes anterior" disabled={!adjacent(-1)} onClick={() => go(adjacent(-1)!)}><ChevronLeft /></button>
          <span>{month}</span>
          <button className="icon" aria-label="Mes siguiente" disabled={!adjacent(1)} onClick={() => go(adjacent(1)!)}><ChevronRight /></button>
        </div>
      </div>
      <div className="dashboard">
        <aside className="keepsakes">
          <button className="polaroid-stack" aria-label="Abrir fotografías del mes" onClick={() => visit("photo")}>
            <span className="polaroid"><img alt="" src={photos[0]?.content.image || "/art/mar.jpg"} /><img className="pencil-heart" alt="" src="/art/corazon.svg" /></span>
          </button>
          <section className="intentions">
            <h2><Target />Intenciones del mes</h2>
            {list("goal").slice(0,5).map(i => <label className="intention" key={i.id}>
              <input type="checkbox" checked={!!i.content.done} disabled={saving}
                onChange={() => saveItem("goal", {...i.content, done: !i.content.done}, i)} /><span aria-hidden="true"><Check /></span>{i.content.title || "Sin título"}
            </label>)}
            {!list("goal").length && <button className="text-link" onClick={() => newItem("goal")}>Añadir intención</button>}
            {list("goal").length > 5 && <button className="text-link" onClick={() => visit("goal")}>Ver todas las intenciones</button>}
          </section>
        </aside>
        <div className="maincol">
          <div className="duo music-row">
            <Playlist month={month} tracks={list("track")} player={player} add={() => newItem("track")} list={() => visit("track")}
              saved={!!favorite} favorite={() => favorite ? open(favorite) : saveItem("favorite", {
                title: playlistName, category: "Playlist", date: String(y).padStart(4,"0") + "-" + String(m).padStart(2,"0") + "-01",
              })} />
            <button className="quote-paper" onClick={() => visit("edit")}>
              <span>{board.content.quote ? "“" + board.content.quote + "”" : "Añadir una frase al mes"}</span>
              <img src="/art/flores-secas.webp" alt="" />
            </button>
          </div>
          <nav className="shortcuts" aria-label="Secciones del mes">
            {shortcuts.map(([key,label,Icon]) => <Magnet key={key} padding={0} maxOffset={2} magnetStrength={30}>
              <button className="tile" onClick={() => visit(key)}><Icon />{label}</button>
            </Magnet>)}
          </nav>
          <section className="reflection">
            <div className="reflection-copy">
              <h2><Pencil />Así se sintió este mes</h2>
              {passage ? <button className="excerpt" onClick={() => open(passage)}>{passage.content.text}</button> :
                <button className="text-link" onClick={() => visit("summary")}>Ver resumen del mes</button>}
              <img src="/art/hortensia.webp" alt="" />
            </div>
            <div className="journal-photos">
              {gallery.map(i => <button key={i.id} onClick={() => open(i)}><img src={i.content.image} alt={i.content.title || "Fotografía"} /></button>)}
              {!photos.length && <button className="add-photo" onClick={() => newItem("photo")}><Camera />Elegir una fotografía</button>}
            </div>
          </section>
          <div className="duo recent">
            <section><h2>Escritos recientes</h2>{prev("entry","Escribir en mi diario")}<button className="text-link" onClick={() => visit("entry")}>Escritos</button></section>
            <section><h2>Recuerdos destacados</h2>{prev("memory","Guardar un recuerdo")}</section>
          </div>
          <div className="row wrap">
            {list("page").map((i) => (
              <button className="light" key={i.id} onClick={() => open(i)}>
                {i.content.title || "Página personal"}
              </button>
            ))}
            <button className="light" onClick={() => newItem("page")}>
              Crear página personal
            </button>
          </div>
          <div className="row wrap">
            <button onClick={() => setQuick(!quick)}>
              Añadir contenido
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
