import { useEffect, useState } from "react";
import { logo } from "./Brand";
import "./splash.css";

export function Splash({ ready, error, retry, finish }: {
  ready: boolean; error: string; retry: () => void; finish: () => void;
}) {
  const [logoShown, setLogoShown] = useState(false);
  useEffect(() => {
    const timer = window.setTimeout(() => setLogoShown(true), 1680);
    return () => clearTimeout(timer);
  }, []);
  const leaving = logoShown && ready && !error;
  useEffect(() => {
    if (!leaving) return;
    const timer = window.setTimeout(finish, 320);
    return () => clearTimeout(timer);
  }, [leaving, finish]);
  return <main className={"vala-splash" + (leaving ? " leaving" : "")} aria-label="Abriendo Vala">
    <img className="splash-art" src={logo} alt="Vala" />
    {error && <div className="splash-status"><p role="alert">{error}</p><button onClick={retry}>Reintentar</button></div>}
  </main>;
}
