import { useState } from "react";
import { Leaf, ArrowRight, LockKeyhole } from "lucide-react";
import { api, HttpError } from "./data";
export function Auth({ ready }: { ready: (id: string) => void }) {
  const [mode, modeSet] = useState("login"),
    [err, errSet] = useState(""),
    [busy, busySet] = useState(false),
    [result, setResult] = useState<any>();
  async function submit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.currentTarget));
    busySet(true);
    errSet("");
    try {
      const res = await api("/" + mode, "POST", data);
      if (res.recovery) setResult(res);
      else ready(res.id);
    } catch (e) {
      errSet(
        mode === "register" && e instanceof HttpError && e.status === 409
          ? "Este correo ya tiene una cuenta. Puedes iniciar sesión."
          : (e as Error).message,
      );
    } finally {
      busySet(false);
    }
  }
  return (
    <main className="auth">
      <section className="album">
        <div className="brand">
          <Leaf /> Entre días
        </div>
        <div className="album-photo">
          <img src="/art/mar.jpg" alt="Atardecer junto al mar" />
        </div>
        <div className="album-title">Mi diario de vida</div>
      </section>
      <section className="access">
        <LockKeyhole size={24} />
        {result ? (
          <>
            <h1>Tu llave de recuperación</h1>
            <p>
              Guárdala en un lugar privado. Con ella podrás cambiar tu
              contraseña.
            </p>
            <code>{result.recovery}</code>
            <button
              onClick={() => {
                if (result.id) ready(result.id);
                else {
                  setResult(null);
                  modeSet("login");
                }
              }}
            >
              Ya la guardé <ArrowRight />
            </button>
          </>
        ) : (
          <>
            <h1>
              {mode === "login"
                ? "Volver a mi diario"
                : mode === "register"
                  ? "Abrir mi diario"
                  : "Recuperar acceso"}
            </h1>
            <form onSubmit={submit}>
              {mode === "register" && (
                <label htmlFor="account-name">
                  Nombre
                  <input
                    id="account-name"
                    name="name"
                    autoComplete="name"
                    maxLength={100}
                    required
                  />
                </label>
              )}
              <label>
                Correo
                <input
                  name="email"
                  type="email"
                  autoComplete="username"
                  spellCheck={false}
                  required
                />
              </label>
              <label>
                {mode === "recover" ? "Nueva contraseña" : "Contraseña"}
                <input
                  name="password"
                  type="password"
                  autoComplete={
                    mode === "login" ? "current-password" : "new-password"
                  }
                  minLength={mode === "login" ? 1 : 10}
                  required
                />
              </label>
              {mode === "recover" && (
                <label>
                  Llave de recuperación
                  <input name="code" type="password" required />
                </label>
              )}
              <button disabled={busy}>
                {mode === "login"
                  ? "Entrar"
                  : mode === "register"
                    ? "Crear mi cuenta"
                    : "Cambiar contraseña"}{" "}
                <ArrowRight />
              </button>
            </form>
            <div className="links">
              {Object.entries({
                login: "Iniciar sesión",
                register: "Crear cuenta",
                recover: "Recuperar acceso",
              })
                .filter(([k]) => k !== mode)
                .map(([k, v]) => (
                  <button
                    className="plain"
                    key={k}
                    onClick={() => {
                      modeSet(k);
                      errSet("");
                    }}
                  >
                    {v}
                  </button>
                ))}
            </div>
          </>
        )}
        {err && <p role="alert">{err}</p>}
      </section>
    </main>
  );
}
