import type { CardFont } from "../cardFonts";
import type { CardTemplate } from "../cardTemplates";
import type { Language } from "../i18n/languages";
import type {
  ApiErrorBody,
  AuthResponse,
  CardSummary,
  CreatedCard,
  SharedCard,
  User,
} from "../types";

const API_BASE = (import.meta.env.VITE_API_BASE ?? "").replace(/\/+$/, "");

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

interface RequestOptions {
  method?: "GET" | "POST";
  body?: unknown;
  token?: string | null;
}

async function request<T>(path: string, { method = "GET", body, token }: RequestOptions = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    method,
    headers: {
      ...(body === undefined ? {} : { "Content-Type": "application/json" }),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const raw = await response.text();
  const payload = raw ? (JSON.parse(raw) as unknown) : null;

  if (!response.ok) {
    const error = (payload ?? {}) as Partial<ApiErrorBody>;
    throw new ApiError(
      response.status,
      error.message ?? `Request failed with status ${response.status}`,
      error.fieldErrors ?? {},
    );
  }
  return payload as T;
}

export const api = {
  register: (email: string, password: string, displayName: string) =>
    request<AuthResponse>("/api/auth/register", {
      method: "POST",
      body: { email, password, displayName },
    }),

  login: (email: string, password: string) =>
    request<AuthResponse>("/api/auth/login", {
      method: "POST",
      body: { email, password },
    }),

  me: (token: string) => request<User>("/api/auth/me", { token }),

  listCards: (token: string) => request<CardSummary[]>("/api/cards", { token }),

  createCard: (
    token: string,
    card: {
      recipientName: string;
      recipientEmail: string;
      message: string;
      template: CardTemplate;
      language: Language;
      font: CardFont;
    },
  ) =>
    request<CreatedCard>("/api/cards", { method: "POST", body: card, token }),

  rotateCode: (token: string, cardId: number) =>
    request<{ accessCode: string }>(`/api/cards/${cardId}/code`, { method: "POST", body: {}, token }),

  openCard: (shareToken: string, accessCode: string) =>
    request<SharedCard>(`/api/cards/shared/${encodeURIComponent(shareToken)}/open`, {
      method: "POST",
      body: { accessCode },
    }),
};
