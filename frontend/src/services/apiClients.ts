import { API_URL, LS_ACCESS, LS_REFRESH } from "@/config";

export class ApiError extends Error {
  status: number;
  body: unknown;
  constructor(status: number, message: string, body?: unknown) {
    super(message);
    this.status = status;
    this.body = body;
  }
}

type Options = Omit<RequestInit, "body"> & { body?: unknown; auth?: boolean };

async function request<T>(path: string, opts: Options = {}): Promise<T> {
  const { body, auth = true, headers, ...rest } = opts;
  const h: Record<string, string> = {
    "Content-Type": "application/json",
    ...(headers as Record<string, string> | undefined),
  };
  if (auth) {
    const token = localStorage.getItem(LS_ACCESS);
    if (token) h.Authorization = `Bearer ${token}`;
  }

  let res: Response;
  try {
    res = await fetch(`${API_URL}${path}`, {
      ...rest,
      headers: h,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(
      0,
      "No se pudo conectar con el servidor. ¿Está corriendo el backend?",
    );
  }

  if (res.status === 204) return undefined as T;

  let data: unknown = null;
  const text = await res.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!res.ok) {
    const msg =
      (data &&
      typeof data === "object" &&
      "message" in (data as Record<string, unknown>)
        ? String((data as Record<string, unknown>).message)
        : null) ?? `Error ${res.status}`;
    throw new ApiError(res.status, msg, data);
  }
  return data as T;
}

export const api = {
  get: <T>(path: string, opts?: Options) =>
    request<T>(path, { ...opts, method: "GET" }),
  post: <T>(path: string, body?: unknown, opts?: Options) =>
    request<T>(path, { ...opts, method: "POST", body }),
  put: <T>(path: string, body?: unknown, opts?: Options) =>
    request<T>(path, { ...opts, method: "PUT", body }),
  patch: <T>(path: string, body?: unknown, opts?: Options) =>
    request<T>(path, { ...opts, method: "PATCH", body }),
  del: <T>(path: string, opts?: Options) =>
    request<T>(path, { ...opts, method: "DELETE" }),
};

export function tryRefreshToken(): Promise<boolean> {
  const refreshToken = localStorage.getItem(LS_REFRESH);
  if (!refreshToken) return Promise.resolve(false);
  return api
    .put<{ accessToken: string; refreshToken?: string }>(
      "/sessions",
      { refreshToken },
      { auth: false },
    )
    .then((tk) => {
      localStorage.setItem(LS_ACCESS, tk.accessToken);
      if (tk.refreshToken) localStorage.setItem(LS_REFRESH, tk.refreshToken);
      return true;
    })
    .catch(() => false);
}
