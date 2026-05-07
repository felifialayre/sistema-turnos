import { API_URL, LS_ACCESS } from "@/config";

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
    throw new ApiError(0, "No se pudo conectar con el servidor. ¿Está corriendo el backend?");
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
    // Para el endpoint de login, el 401 tiene mensajes descriptivos del backend — no interceptar
    const isLoginEndpoint = path === "/sessions";

    if (!isLoginEndpoint && (res.status === 401 || res.status === 403)) {
      throw new ApiError(res.status, "Sesión expirada. Iniciá sesión nuevamente para continuar.", data);
    }

    if (res.status === 409) {
      throw new ApiError(409, "Ya existe un servicio con ese nombre. Elegí otro nombre para continuar.", data);
    }

    // Leer el mensaje del backend — puede ser texto plano o JSON con campo "message"
    const msg =
      typeof data === "string" && data.length > 0
        ? data
        : (data && typeof data === "object" && "message" in (data as Record<string, unknown>)
            ? String((data as Record<string, unknown>).message)
            : null) ?? `Error ${res.status}`;

    throw new ApiError(res.status, msg, data);
  }
  return data as T;
}

export const api = {
  get: <T>(path: string, opts?: Options) => request<T>(path, { ...opts, method: "GET" }),
  post: <T>(path: string, body?: unknown, opts?: Options) => request<T>(path, { ...opts, method: "POST", body }),
  put: <T>(path: string, body?: unknown, opts?: Options) => request<T>(path, { ...opts, method: "PUT", body }),
  patch: <T>(path: string, body?: unknown, opts?: Options) => request<T>(path, { ...opts, method: "PATCH", body }),
  del: <T>(path: string, opts?: Options) => request<T>(path, { ...opts, method: "DELETE" }),
};
