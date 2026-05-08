import { type ReactNode, createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

import { LS_ACCESS, LS_REFRESH, LS_USER } from "@/config";
import { api } from "@/services/apiClient";

// Clave persistente que NO se borra al cerrar sesión
const LS_HAS_EMPLOYEES_PREF = "turnosapp_has_employees_pref";

export type UserRole = "ADMIN" | "USER";

export interface SessionUser {
  username: string;
  nombre: string;
  rubro: string;
  role: UserRole;
  hasEmployees?: boolean;
  telegramBotLink?: string;
  publicBookingUrl?: string;
}

interface TokenResponse {
  accessToken: string;
  refreshToken?: string;
}

interface AuthCtx {
  user: SessionUser | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  signup: (data: SignupPayload) => Promise<void>;
  logout: () => void;
  updateUser: (patch: Partial<SessionUser>) => void;
  updateHasEmployees: (value: boolean) => void;
  loginWithTokens: (accessToken: string, refreshToken: string) => void;
}

export interface SignupPayload {
  username: string;
  password: string;
  nombre: string;
  rubro: string;
  role?: UserRole;
}

const Ctx = createContext<AuthCtx | null>(null);

// --- Helpers ---
function clearStoredSession() {
  localStorage.removeItem(LS_ACCESS);
  localStorage.removeItem(LS_REFRESH);
  localStorage.removeItem(LS_USER);
}

function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const payload = token.split(".")[1];
    if (!payload) return null;
    const base64 = payload.replace(/-/g, "+").replace(/_/g, "/");
    const paddedBase64 = base64.padEnd(Math.ceil(base64.length / 4) * 4, "=");
    const json = decodeURIComponent(
      atob(paddedBase64)
        .split("")
        .map((c) => "%" + c.charCodeAt(0).toString(16).padStart(2, "0"))
        .join(""),
    );
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

function hasActiveAccessToken(): boolean {
  const token = localStorage.getItem(LS_ACCESS);
  if (!token) return false;
  const payload = decodeJwtPayload(token);
  if (!payload) return false;
  return typeof payload.exp === "number" && payload.exp * 1000 > Date.now();
}

function readUser(): SessionUser | null {
  try {
    if (!hasActiveAccessToken()) {
      clearStoredSession();
      return null;
    }
    const raw = localStorage.getItem(LS_USER);
    if (!raw) return null;

    const user = JSON.parse(raw) as SessionUser;

    const savedPref = localStorage.getItem(LS_HAS_EMPLOYEES_PREF);
    if (savedPref !== null) {
      user.hasEmployees = savedPref === "true";
    }

    return user;
  } catch {
    return null;
  }
}

function parseToken(accessToken: string): SessionUser {
  const payload = decodeJwtPayload(accessToken);
  if (!payload || typeof payload.sub !== "string") {
    throw new Error("Token de sesión inválido");
  }

  const savedPref = localStorage.getItem(LS_HAS_EMPLOYEES_PREF);
  const hasEmployeesFinal = savedPref !== null ? savedPref === "true" : !!payload.hasEmployees;

  return {
    username: payload.sub,
    nombre: typeof payload.name === "string" ? payload.name : payload.sub.split("@")[0],
    rubro: typeof payload.category === "string" ? payload.category : "Sin definir",
    role: payload.role === "ADMIN" ? "ADMIN" : "USER",
    telegramBotLink: payload.telegramBotLink as string,
    publicBookingUrl: payload.publicBookingUrl as string,
    hasEmployees: hasEmployeesFinal,
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>(() => readUser());
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const handleStorageChange = (event: StorageEvent) => {
      if (event.key === LS_ACCESS && !event.newValue) setUser(null);
      if (event.key === LS_USER && event.newValue) setUser(JSON.parse(event.newValue) as SessionUser);
    };
    window.addEventListener("storage", handleStorageChange);
    return () => window.removeEventListener("storage", handleStorageChange);
  }, []);

  const persist = (u: SessionUser, tk: TokenResponse) => {
    localStorage.setItem(LS_ACCESS, tk.accessToken);
    if (tk.refreshToken) localStorage.setItem(LS_REFRESH, tk.refreshToken);
    localStorage.setItem(LS_USER, JSON.stringify(u));
    setUser(u);
  };

  const login = useCallback(async (username: string, password: string) => {
    setLoading(true);
    try {
      const tk = await api.post<TokenResponse>("/sessions", { username, password }, { auth: false });
      const u = parseToken(tk.accessToken);
      persist(u, tk);
    } finally {
      setLoading(false);
    }
  }, []);

  const signup = useCallback(async (data: SignupPayload) => {
    setLoading(true);
    try {
      const payload = { ...data, role: data.role ?? "ADMIN" };
      await api.post<string>("/users", payload, { auth: false });
    } finally {
      setLoading(false);
    }
  }, []);

  const logout = useCallback(() => {
    clearStoredSession();
    setUser(null);
  }, []);

  const updateUser = useCallback((patch: Partial<SessionUser>) => {
    setUser((prev) => {
      if (!prev) return prev;
      const next = { ...prev, ...patch };
      localStorage.setItem(LS_USER, JSON.stringify(next));
      return next;
    });
  }, []);

  const updateHasEmployees = useCallback(
    (value: boolean) => {
      localStorage.setItem(LS_HAS_EMPLOYEES_PREF, String(value));
      updateUser({ hasEmployees: value });
    },
    [updateUser],
  );

  const loginWithTokens = useCallback((accessToken: string, refreshToken: string) => {
    const u = parseToken(accessToken);
    persist(u, { accessToken, refreshToken });
  }, []);

  const value = useMemo<AuthCtx>(
    () => ({ user, loading, login, signup, logout, updateUser, updateHasEmployees, loginWithTokens }),
    [user, loading, login, signup, logout, updateUser, updateHasEmployees, loginWithTokens],
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const v = useContext(Ctx);
  if (!v) throw new Error("useAuth fuera de AuthProvider");
  return v;
}
