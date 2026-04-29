import { type ReactNode, createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

import { DEMO_FALLBACK, LS_ACCESS, LS_REFRESH, LS_USER } from "@/config";
import { ApiError, api } from "@/services/apiClient";

export type UserRole = "ADMIN" | "USER";

export interface SessionUser {
  username: string; // email
  nombre: string;
  rubro: string; // ej: "Peluquería", "Médico", etc
  role: UserRole;
  hasEmployees?: boolean; // flag dinámico para mostrar/ocultar cards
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
}

export interface SignupPayload {
  username: string; // email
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

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>(() => readUser());
  const [loading, setLoading] = useState(false);

  // Si hay token pero no user, intentamos rehidratar.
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
      let tk: TokenResponse;
      try {
        tk = await api.post<TokenResponse>("/sessions", { username, password }, { auth: false });
      } catch (err) {
        if (DEMO_FALLBACK && err instanceof ApiError && err.status === 0) {
          // Modo demo: validamos contra usuarios registrados localmente.
          const demoUsers = JSON.parse(localStorage.getItem("ta_demo_users") ?? "[]") as Array<
            SessionUser & { password: string }
          >;
          const found = demoUsers.find((u) => u.username === username && u.password === password);
          if (!found) throw new ApiError(401, "Email o contraseña incorrectos.");
          const u: SessionUser = {
            username: found.username,
            nombre: found.nombre,
            rubro: found.rubro,
            role: found.role,
            hasEmployees: found.hasEmployees,
          };
          persist(u, { accessToken: "demo-token-" + Date.now() });
          return;
        }
        throw err;
      }
      const previous = readUser();
      const u: SessionUser =
        previous && previous.username === username
          ? previous
          : { username, nombre: username.split("@")[0], rubro: "Sin definir", role: "USER" };
      persist(u, tk);
    } finally {
      setLoading(false);
    }
  }, []);

  const signup = useCallback(async (data: SignupPayload) => {
    setLoading(true);
    try {
      const payload = { ...data, role: data.role ?? "USER" };
      let tk: TokenResponse;
      try {
        tk = await api.post<TokenResponse>("/users", payload, { auth: false });
      } catch (err) {
        if (DEMO_FALLBACK && err instanceof ApiError && err.status === 0) {
          // Modo demo: guardamos al usuario en localStorage.
          const demoUsers = JSON.parse(localStorage.getItem("ta_demo_users") ?? "[]") as Array<
            SessionUser & { password: string }
          >;
          if (demoUsers.some((u) => u.username === data.username)) {
            throw new ApiError(409, "Ya existe una cuenta con ese email.");
          }
          demoUsers.push({ ...data, role: payload.role, password: data.password });
          localStorage.setItem("ta_demo_users", JSON.stringify(demoUsers));
          tk = { accessToken: "demo-token-" + Date.now() };
        } else {
          throw err;
        }
      }
      const u: SessionUser = {
        username: data.username,
        nombre: data.nombre,
        rubro: data.rubro,
        role: payload.role,
      };
      persist(u, tk);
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

  const value = useMemo<AuthCtx>(
    () => ({ user, loading, login, signup, logout, updateUser }),
    [user, loading, login, signup, logout, updateUser],
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const v = useContext(Ctx);
  if (!v) throw new Error("useAuth fuera de AuthProvider");
  return v;
}
