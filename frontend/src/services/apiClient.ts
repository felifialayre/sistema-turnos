import { API_URL, LS_ACCESS, LS_CLIENT_ACCESS } from "@/config";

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
  const requestHeaders: Record<string, string> = {
    "Content-Type": "application/json",
    ...(headers as Record<string, string> | undefined),
  };
  if (auth) {
    const isClientRoute = path.startsWith("/client/");
    const token = isClientRoute
      ? localStorage.getItem(LS_CLIENT_ACCESS) ?? localStorage.getItem(LS_ACCESS)
      : localStorage.getItem(LS_ACCESS) ?? localStorage.getItem(LS_CLIENT_ACCESS);
    if (token) requestHeaders.Authorization = `Bearer ${token}`;
  }

  let response: Response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...rest,
      headers: requestHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, "No se pudo conectar con el servidor. ¿Está corriendo el backend?");
  }

  if (response.status === 204) return undefined as T;

  let data: unknown = null;
  const text = await response.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    const isLoginEndpoint = path === "/sessions";

    if (!isLoginEndpoint && (response.status === 401 || response.status === 403)) {
      throw new ApiError(response.status, "Sesión expirada. Iniciá sesión nuevamente para continuar.", data);
    }

    const message =
      typeof data === "string" && data.length > 0
        ? data
        : (data && typeof data === "object" && "message" in (data as Record<string, unknown>)
            ? String((data as Record<string, unknown>).message)
            : null) ?? `Error ${response.status}`;

    throw new ApiError(response.status, message, data);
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
