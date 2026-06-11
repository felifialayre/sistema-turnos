import { z } from "zod";

import { UserRole } from "@/models/enums";

export const SignupRequestSchema = z.object({
  username: z.string(),
  email: z.string().email("Debe tener un formato de correo válido"),
  nombre: z.string().min(1, "El nombre es obligatorio"),
  rubro: z.string().min(1, "El rubro es obligatorio"),
  password: z.string().min(8, "La contraseña debe tener al menos 8 caracteres"),
  role: z.enum([UserRole.USER, UserRole.ADMIN]),
});

export type SignupRequest = z.infer<typeof SignupRequestSchema>;

export const LoginRequestSchema = z.object({
  username: z.string().min(1, "El usuario es obligatorio"),
  password: z.string().min(1, "La contraseña debe tener al menos 8 caracteres"),
});

export type LoginRequest = z.infer<typeof LoginRequestSchema>;

export const AuthResponseSchema = z.object({
  accessToken: z.string().min(1),
  refreshToken: z.string().min(1),
});

export type AuthResponse = z.infer<typeof AuthResponseSchema>;
