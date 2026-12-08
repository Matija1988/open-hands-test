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
}

export interface CardSummary {
  id: number;
  recipientName: string;
  recipientEmail: string;
  shareUrl: string;
  createdAt: string;
  openedAt?: string;
  openCount: number;
}

export interface SharedCard {
  recipientName: string;
  senderName: string;
  message: string;
  createdAt: string;
  openedAt?: string;
  openCount: number;
}

export interface ApiErrorBody {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}
