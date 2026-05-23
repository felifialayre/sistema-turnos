export const API_URL: string =
  window._env_?.baseApiUrl ?? (import.meta.env.VITE_API_URL as string | undefined) ?? "http://localhost:8080";

export const DEMO_FALLBACK: boolean = (import.meta.env.VITE_DEMO_FALLBACK as string | undefined) !== "false";

// Keys for the service provider (ADMIN)
export const LS_ACCESS = "ta_access_token";
export const LS_REFRESH = "ta_refresh_token";
export const LS_USER = "ta_user";

// Keys for the client (USER)
export const LS_CLIENT_ACCESS = "ta_client_access_token";
export const LS_CLIENT_REFRESH = "ta_client_refresh_token";
export const LS_CLIENT_USER = "ta_client_user";
export const LS_ONBOARDING_DONE = "ta_onboarding_done";