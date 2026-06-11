/* eslint-disable react-refresh/only-export-components */
import React, { Dispatch, useCallback, useContext, useState } from "react";

import { AuthResponse, AuthResponseSchema } from "@/models/Login";
import { useRefresh } from "@/services/UserServices";
import { UserRole } from "@/models/enums";

const TOKEN_STORAGE_KEY = "tokens";

type TokenContextData =
  | {
      state: "LOGGED_OUT";
    }
  | {
      state: "REFRESHING";
      tokenPromise: Promise<AuthResponse>;
    }
  | {
      state: "LOGGED_IN";
      tokens: AuthResponse;
    };

const TokenContext = React.createContext<[TokenContextData, Dispatch<TokenContextData>] | null>(null);

export const TokenProvider = ({ children }: React.PropsWithChildren) => {
  const [state, setInternalState] = useState<TokenContextData>(getInitialTokenState);
  const setState = useCallback(
    (state: TokenContextData) => {
      if (state.state === "LOGGED_IN") {
        localStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(state.tokens));
      } else {
        localStorage.removeItem(TOKEN_STORAGE_KEY);
      }
      setInternalState(state);
    },
    [setInternalState],
  );
  return <TokenContext.Provider value={[state, setState]}>{children}</TokenContext.Provider>;
};

export function useToken() {
  const context = useContext(TokenContext);
  if (context === null) {
    throw new Error("React tree should be wrapped in TokenProvider");
  }
  return context;
}

export function useAccessTokenGetter() {
  const [tokenState] = useToken();

  return async function getAccessToken() {
    switch (tokenState.state) {
      case "LOGGED_OUT":
        throw new Error("Auth needed for service");
      case "REFRESHING":
        return (await tokenState.tokenPromise).accessToken;
      case "LOGGED_IN":
        return tokenState.tokens.accessToken;
      default:
        // Make the compiler check this is unreachable
        return tokenState satisfies never;
    }
  };
}

export { UserRole };

export function useUserRole(): UserRole | null {
  const [tokenState] = useToken();

  if (tokenState.state !== "LOGGED_IN") {
    return null;
  }

  return parseJwtRole(tokenState.tokens.accessToken);
}

export function useHandleResponse() {
  const { mutate } = useRefresh();

  return async function handleResponse<T>(response: Response, parse: (json: unknown) => T) {
    if (response.status === 401) {
      mutate();
      throw new Error("Attempting token refresh");
    } else if (response.ok) {
      return parse(await response.json());
    } else {
      throw new Error(`Failed with status ${response.status}: ${await response.text()}`);
    }
  };
}

const getInitialTokenState = (): TokenContextData => {
  const storedData = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (storedData) {
    try {
      const tokens = AuthResponseSchema.parse(JSON.parse(storedData));
      return { state: "LOGGED_IN", tokens };
    } catch (err) {
      console.error(err);
    }
  }
  return { state: "LOGGED_OUT" };
};

function parseJwtRole(token: string): UserRole | null {
  try {
    const payload = token.split(".")[1];
    if (!payload) {
      return null;
    }

    const base64 = payload.replace(/-/g, "+").replace(/_/g, "/");
    const paddedBase64 = base64.padEnd(Math.ceil(base64.length / 4) * 4, "=");
    const parsedPayload = JSON.parse(atob(paddedBase64)) as { role?: unknown };

    return parsedPayload.role === UserRole.USER || parsedPayload.role === UserRole.ADMIN ? parsedPayload.role : null;
  } catch (err) {
    console.error(err);
    return null;
  }
}
