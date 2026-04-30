import { type ReactNode, createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

import { LS_ACCESS, LS_REFRESH, LS_USER } from "@/config";
import { api } from "@/services/apiClient";

export type UserRole = "ADMIN" | "USER";

export interface SessionUser {
  username: string;
  nombre: string;
  rubro: string;
  role: UserRole;
  hasEmployees?: boolean;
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

function readUser(): SessionUser | null {
  try {
    const raw = localStorage.getItem(LS_USER);
    return raw ? (JSON.parse(raw) as SessionUser) : null;
  } catch {
    return null;
  }
}

function parseToken(accessToken: string): SessionUser {
  const base64 = accessToken.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
  const json = decodeURIComponent(
    atob(base64)
      .split("")
      .map((c) => "%" + c.charCodeAt(0).toString(16).padStart(2, "0"))
      .join("")
  );
  const payload = JSON.parse(json);
  return {
    username: payload.sub,
    nombre: payload.name ?? payload.sub.split("@")[0],
    rubro: payload.category ?? "Sin definir",
    role: payload.role ?? "USER",
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>(() => readUser());
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!user) {
      const u = readUser();
      if (u) setUser(u);
    }
  }, [user]);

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
    localStorage.removeItem(LS_ACCESS);
    localStorage.removeItem(LS_REFRESH);
    localStorage.removeItem(LS_USER);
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

  const loginWithTokens = useCallback((accessToken: string, refreshToken: string) => {
    const u = parseToken(accessToken);
    persist(u, { accessToken, refreshToken });
  }, []);

  const value = useMemo<AuthCtx>(
    () => ({ user, loading, login, signup, logout, updateUser, loginWithTokens }),
    [user, loading, login, signup, logout, updateUser, loginWithTokens],
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const v = useContext(Ctx);
  if (!v) throw new Error("useAuth fuera de AuthProvider");
  return v;
}
