export function coverFocusKey(user: string, path: string, image?: string) {
  return JSON.stringify(["cover-focus", user, path, image || "default"]);
}

export function readFocus(key: string): [number, number] {
  try {
    const xy = JSON.parse(localStorage.getItem(key) || "null");
    if (Array.isArray(xy) && xy.length === 2 && xy.every(n => Number.isFinite(n) && n >= 0 && n <= 100))
      return [xy[0], xy[1]];
  } catch { /* Storage can be unavailable in private browsing. */ }
  return [50, 50];
}
