import { useRef, useState } from "react";
import { ChevronLeft, ChevronRight, Pencil, Trash2, X } from "lucide-react";
import type { Item } from "./data";
import { BackButton } from "./BackButton";

export function Memories({items, back, add, edit, remove}: {
  items: Item[];
  back: () => void;
  add: () => void;
  edit: (item: Item) => void;
  remove: (item: Item) => void;
}) {
  const [newestFirst, setNewestFirst] = useState(true);
  const [selectedId, setSelectedId] = useState<string>();
  const dialog = useRef<HTMLDialogElement>(null);
  const photos = items.filter(item => item.content.image).sort((a, b) => {
    const dates = (a.content.date ?? "").localeCompare(b.content.date ?? "");
    return newestFirst ? -dates : dates;
  });
  const index = photos.findIndex(item => item.id === selectedId);
  const photo = photos[index];
  const move = (offset: number) => {
    const next = index + offset;
    if (next >= 0 && next < photos.length) setSelectedId(photos[next].id);
  };

  return <article className="sheet memories">
    <header className="row wrap">
      <BackButton onClick={back} />
      <button type="button" onClick={add}>Añadir recuerdo</button>
    </header>
    <div className="memory-heading">
      <h1>Recuerdos</h1>
      {photos.length > 1 && <div className="memory-sort" role="group" aria-label="Orden de las fotos">
        <button type="button" aria-pressed={newestFirst} onClick={() => setNewestFirst(true)}>Recientes</button>
        <button type="button" aria-pressed={!newestFirst} onClick={() => setNewestFirst(false)}>Antiguas</button>
      </div>}
    </div>
    {photos.length ? <ul className="memory-grid" aria-label="Galería de recuerdos">
      {photos.map((item, i) => <li key={item.id}>
        <button type="button" className="memory-picture" onClick={() => {
          setSelectedId(item.id);
          dialog.current?.showModal();
        }} aria-label={`Ampliar foto ${i + 1} de ${photos.length}`}>
          <img src={item.content.image} alt="" loading="lazy" decoding="async" />
        </button>
      </li>)}
    </ul> : <p className="empty">Aún no hay fotos de recuerdos en este mes.</p>}
    <dialog className="memory-dialog" ref={dialog} aria-label="Foto del recuerdo">
      <button type="button" className="icon" aria-label="Cerrar foto" onClick={() => dialog.current?.close()}>
        <X aria-hidden="true" />
      </button>
      {photo && <>
        <img src={photo.content.image} alt={photo.content.date ? "Recuerdo del " + photo.content.date : "Recuerdo del mes"} />
        {photos.length > 1 && <nav className="memory-controls" aria-label="Navegar recuerdos">
          <button type="button" className="light" aria-label="Foto anterior" aria-disabled={index === 0} onClick={() => move(-1)}>
            <ChevronLeft aria-hidden="true" />
          </button>
          <span aria-live="polite">{index + 1} / {photos.length}</span>
          <button type="button" className="light" aria-label="Foto siguiente" aria-disabled={index === photos.length - 1} onClick={() => move(1)}>
            <ChevronRight aria-hidden="true" />
          </button>
        </nav>}
        <div className="row wrap">
          {photo.content.date && <time dateTime={photo.content.date}>{photo.content.date}</time>}
          <button type="button" className="plain" onClick={() => { dialog.current?.close(); edit(photo); }}>
            <Pencil aria-hidden="true" />Editar foto o fecha
          </button>
          <button type="button" className="plain" onClick={() => { dialog.current?.close(); remove(photo); }}>
            <Trash2 aria-hidden="true" />Enviar a papelera
          </button>
        </div>
      </>}
    </dialog>
  </article>;
}
