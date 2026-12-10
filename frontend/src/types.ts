import type { CardFont } from "./cardFonts";
import type { CardTemplate } from "./cardTemplates";
import type { Language } from "./i18n/languages";

export interface User {
  id: number;
  email: string;
  displayName: string;
}

export interface AuthResponse {
  token: string;
  expiresInSeconds: number;
  user: User;
}

export type EmailDelivery = "SENT" | "FAILED" | "DISABLED";

export interface CreatedCard {
  id: number;
  recipientName: string;
  recipientEmail: string;
  message: string;
  shareUrl: string;
  accessCode: string;
  createdAt: string;
  emailStatus: EmailDelivery;
  template: CardTemplate;
  language: Language;
  font: CardFont;
}

export interface CardSummary {
  id: number;
  recipientName: string;
  recipientEmail: string;
  shareUrl: string;
  createdAt: string;
  openedAt?: string;
  openCount: number;
  template: CardTemplate;
  language: Language;
  font: CardFont;
}

export interface SharedCard {
  recipientName: string;
  senderName: string;
  message: string;
  createdAt: string;
  openedAt?: string;
  openCount: number;
  template: CardTemplate;
  language: Language;
  font: CardFont;
}

export interface ApiErrorBody {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}
