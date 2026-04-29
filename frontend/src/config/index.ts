// Base URL del backend Spring.
// En Docker, viene de window._env_.baseApiUrl (inyectado por run.sh).
// En desarrollo local, viene de VITE_API_URL en el .env.
export const API_URL: string =
  window._env_?.baseApiUrl ??
  (import.meta.env.VITE_API_URL as string | undefined) ??
  "http://localhost:8080";

export const DEMO_FALLBACK: boolean =
  (import.meta.env.VITE_DEMO_FALLBACK as string | undefined) !== "false";

export const LS_ACCESS = "ta_access_token";
export const LS_REFRESH = "ta_refresh_token";
export const LS_USER = "ta_user";