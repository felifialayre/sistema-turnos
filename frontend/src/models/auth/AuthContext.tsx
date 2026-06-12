import { type ReactNode, createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

import { LS_ACCESS, LS_REFRESH, LS_USER, LS_CLIENT_ACCESS, LS_CLIENT_REFRESH, LS_CLIENT_USER } from "@/config";
import { api } from "@/services/apiClient";
import { UserRole } from "@/models/enums";

const LS_HAS_EMPLOYEES_PREF = "turnosapp_has_employees_pref";

export { UserRole };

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

interface AuthContextValue {
  user: SessionUser | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<SessionUser>;
  signup: (data: SignupPayload) => Promise<void>;
  logout: () => void;
  updateUser: (patch: Partial<SessionUser>) => void;
  updateHasEmployees: (value: boolean) => void;
  loginWithTokens: (accessToken: string, refreshToken: string) => SessionUser;
}

export interface SignupPayload {
  username: string;
  password: string;
  nombre: string;
  apellido?: string;
  rubro: string;
  role?: UserRole;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function keysForRole(role: UserRole) {
  return role === UserRole.USER
    ? { access: LS_CLIENT_ACCESS, refresh: LS_CLIENT_REFRESH, user: LS_CLIENT_USER }
    : { access: LS_ACCESS, refresh: LS_REFRESH, user: LS_USER };
}

function clearStoredSession() {
  localStorage.removeItem(LS_ACCESS);
  localStorage.removeItem(LS_REFRESH);
  localStorage.removeItem(LS_USER);
  localStorage.removeItem(LS_CLIENT_ACCESS);
  localStorage.removeItem(LS_CLIENT_REFRESH);
  localStorage.removeItem(LS_CLIENT_USER);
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
        .map((character) => "%" + character.charCodeAt(0).toString(16).padStart(2, "0"))
        .join(""),
    );
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

function readUser(): SessionUser | null {
  try {
    const adminToken = localStorage.getItem(LS_ACCESS);
    if (adminToken) {
      const payload = decodeJwtPayload(adminToken);
      if (payload && typeof payload.exp === "number" && payload.exp * 1000 > Date.now()) {
        const raw = localStorage.getItem(LS_USER);
        if (raw) {
          const user = JSON.parse(raw) as SessionUser;
          const savedPref = localStorage.getItem(LS_HAS_EMPLOYEES_PREF);
          if (savedPref !== null) user.hasEmployees = savedPref === "true";
          return user;
        }
      }
    }
    const clientToken = localStorage.getItem(LS_CLIENT_ACCESS);
    if (clientToken) {
      const payload = decodeJwtPayload(clientToken);
      if (payload && typeof payload.exp === "number" && payload.exp * 1000 > Date.now()) {
        const raw = localStorage.getItem(LS_CLIENT_USER);
        if (raw) return JSON.parse(raw) as SessionUser;
      }
    }
    return null;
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
    role: payload.role === UserRole.ADMIN ? UserRole.ADMIN : UserRole.USER,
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

  const persist = (sessionUser: SessionUser, tokenResponse: TokenResponse) => {
    const keys = keysForRole(sessionUser.role);
    localStorage.setItem(keys.access, tokenResponse.accessToken);
    if (tokenResponse.refreshToken) localStorage.setItem(keys.refresh, tokenResponse.refreshToken);
    localStorage.setItem(keys.user, JSON.stringify(sessionUser));
    setUser(sessionUser);
  };

  const login = useCallback(async (username: string, password: string) => {
    setLoading(true);
    try {
      const tokenResponse = await api.post<TokenResponse>("/sessions", { username, password }, { auth: false });
      const sessionUser = parseToken(tokenResponse.accessToken);
      persist(sessionUser, tokenResponse);
      return sessionUser;
    } finally {
      setLoading(false);
    }
  }, []);

  const signup = useCallback(async (data: SignupPayload) => {
    setLoading(true);
    try {
      const payload = { ...data, role: data.role ?? UserRole.ADMIN };
      await api.post<string>("/users", payload, { auth: false });
    } finally {
      setLoading(false);
    }
  }, []);

  const logout = useCallback(() => {
    if (user) {
      const keys = keysForRole(user.role);
      localStorage.removeItem(keys.access);
      localStorage.removeItem(keys.refresh);
      localStorage.removeItem(keys.user);
    } else {
      clearStoredSession();
    }
    setUser(null);
  }, [user]);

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
    const sessionUser = parseToken(accessToken);
    persist(sessionUser, { accessToken, refreshToken });
    return sessionUser;
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ user, loading, login, signup, logout, updateUser, updateHasEmployees, loginWithTokens }),
    [user, loading, login, signup, logout, updateUser, updateHasEmployees, loginWithTokens],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth fuera de AuthProvider");
  return context;
}

export function useClientAuth() {
  const { user, logout } = useAuth();
  const clientUser = (() => {
    try {
      const token = localStorage.getItem(LS_CLIENT_ACCESS);
      if (!token) return null;
      const payload = decodeJwtPayload(token);
      if (!payload || typeof payload.exp !== "number" || payload.exp * 1000 <= Date.now()) return null;
      const raw = localStorage.getItem(LS_CLIENT_USER);
      return raw ? JSON.parse(raw) as SessionUser : null;
    } catch { return null; }
  })();
  return { user: clientUser ?? (user?.role === UserRole.USER ? user : null), logout };
}