import { useEffect, useRef, useState } from "react";
import { Heart, ListMusic, Pause, Play, Repeat, Shuffle, SkipBack, SkipForward } from "lucide-react";
import type { Item } from "./data";

function shuffledQueue(tracks: Item[], first: Item) {
  const rest = tracks.filter(t => t.id !== first.id);
  for (let i = rest.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [rest[i], rest[j]] = [rest[j], rest[i]];
  }
  return [first, ...rest];
}

export function useJournalAudio() {
  const audio = useRef<HTMLAudioElement>(null);
  const [queue, setQueue] = useState<Item[]>([]);
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const [duration, setDuration] = useState(0);
  const original = useRef<Item[]>([]);
  const [shuffle, markShuffle] = useState(false);
  const [repeat, setRepeat] = useState(false);
  const current = queue[index];

  function play(items: Item[], selected: number) {
    const track = items[selected];
    if (!track?.content.url) return;
    const playable = items.filter(i => i.content.url);
    original.current = playable;
    const ordered = shuffle ? shuffledQueue(playable, track) : playable;
    setQueue(ordered);
    setIndex(ordered.findIndex(i => i.id === track.id));
    if (current?.id === track.id) void audio.current?.play().catch(() => setPlaying(false));
  }
  function setShuffle(enabled: boolean) {
    markShuffle(enabled);
    if (!current) return;
    const ordered = enabled ? shuffledQueue(original.current, current) : original.current;
    setQueue(ordered);
    setIndex(ordered.findIndex(track => track.id === current.id));
  }
  function step(direction: number, ended = false) {
    if (!queue.length || (ended && !repeat && index === queue.length - 1)) return;
    const next = (index + direction + queue.length) % queue.length;
    if (next === index && audio.current) {
      audio.current.currentTime = 0;
      void audio.current.play().catch(() => setPlaying(false));
    }
    setIndex(next);
  }
  function close() {
    audio.current?.pause();
    setQueue([]);
    setIndex(0);
  }
  return { audio, current, play, step, close, playing, setPlaying, elapsed, setElapsed,
    duration, setDuration, shuffle, setShuffle, repeat, setRepeat };
}
export type Playback = ReturnType<typeof useJournalAudio>;

function time(seconds: number) {
  const value = Math.floor(seconds);
  return Math.floor(value / 60) + ":" + String(value % 60).padStart(2, "0");
}

// Read headers one file at a time. Only report a total when every duration is known.
function useDurations(tracks: Item[]) {
  const sources = JSON.stringify(tracks.map(t => t.content.url || ""));
  const [durations, setDurations] = useState<Record<string, number>>({});
  useEffect(() => {
    const urls: string[] = JSON.parse(sources);
    let cancelled = false;
    const probe = new Audio();
    probe.preload = "metadata";
    let timer: ReturnType<typeof setTimeout>;
    const pending = [...new Set(urls.filter(Boolean))];
    function advance() {
      clearTimeout(timer);
      if (cancelled) return;
      const url = pending.shift();
      if (!url) return;
      probe.onloadedmetadata = () => {
        const value = probe.duration;
        if (Number.isFinite(value)) setDurations(prev => ({ ...prev, [url]: value }));
        advance();
      };
      probe.onerror = advance;
      probe.src = url;
      timer = setTimeout(advance, 8000);
    }
    advance();
    return () => {
      cancelled = true;
      clearTimeout(timer);
      probe.onloadedmetadata = probe.onerror = null;
      probe.removeAttribute("src");
      probe.load();
    };
  }, [sources]);
  return durations;
}

export function Playlist({ month, tracks, player, add, list, favorite, saved }: {
  month: string; tracks: Item[]; player: Playback; add: () => void; list: () => void;
  favorite: () => void; saved: boolean;
}) {
  const durations = useDurations(tracks);
  const active = tracks.some(t => t.id === player.current?.id);
  const first = tracks.findIndex(t => t.content.url);
  const track = active ? player.current : tracks[first];
  const duration = active ? player.duration : durations[track?.content.url || ""] || 0;
  const elapsed = active ? player.elapsed : 0;
  const total = tracks.reduce((sum,t) => sum + (durations[t.content.url || ""] ?? NaN), 0);
  function start() {
    if (active && player.playing) player.audio.current?.pause();
    else if (active) void player.audio.current?.play().catch(() => player.setPlaying(false));
    else if (track) player.play(tracks, tracks.findIndex(t => t.id === track.id));
  }
  function skip(direction: number) {
    if (active) player.step(direction);
    else {
      const playable = tracks.filter(t => t.content.url);
      player.play(playable, direction < 0 ? playable.length - 1 : Math.min(1, playable.length - 1));
    }
  }
  return <section className="music-paper" aria-label="Playlist del mes">
    <img className="album-art" alt="" src="/art/album-mar.webp" />
    <div className="music-body">
      <div className="music-heading">
        <h2>Mi playlist de {month.toLowerCase()}</h2>
        <button className="icon" aria-label={saved ? "Abrir playlist favorita" : "Guardar playlist en favoritos"} onClick={favorite}><Heart fill={saved ? "currentColor" : "none"} /></button>
        <button className="icon" aria-label="Ver lista de canciones" onClick={list}><ListMusic /></button>
      </div>
      <div className="track-meta">{tracks.length ? <>{tracks.length} {tracks.length === 1 ? "canción" : "canciones"}{Number.isFinite(total) && " · " + time(total)}</> : <>Sin canciones · <button className="text-link" onClick={add}>Añadir canción</button></>}</div>
      <div className="transport">
        <button className="icon" disabled={first < 0} aria-pressed={player.shuffle} aria-label="Reproducción aleatoria" onClick={() => player.setShuffle(!player.shuffle)}><Shuffle /></button>
        <button className="icon" disabled={first < 0} aria-label="Canción anterior" onClick={() => skip(-1)}><SkipBack /></button>
        <button className="play-disc" disabled={first < 0} aria-label={active && player.playing ? "Pausar" : "Reproducir"} onClick={start}>{active && player.playing ? <Pause /> : <Play />}</button>
        <button className="icon" disabled={first < 0} aria-label="Siguiente canción" onClick={() => skip(1)}><SkipForward /></button>
        <button className="icon" disabled={first < 0} aria-pressed={player.repeat} aria-label="Repetir playlist" onClick={() => player.setRepeat(!player.repeat)}><Repeat /></button>
      </div>
      <div className="timeline"><span>{track ? time(elapsed) : "–:––"}</span><input type="range" aria-label="Posición de reproducción" min="0" max={duration || 1} step="0.1" value={Math.min(elapsed,duration)} disabled={!active || !duration} onChange={e => {
        if (player.audio.current) player.audio.current.currentTime = Number(e.target.value);
      }} /><span>{duration ? time(duration) : "–:––"}</span></div>
    </div>
  </section>;
}
