import { z } from "zod";

export const CatalogServiceSchema = z.object({
  id: z.number(),
  name: z.string(),
  durationMinutes: z.number(),
  price: z.string(),
  active: z.boolean(),
});

export type CatalogService = z.infer<typeof CatalogServiceSchema>;

const PriceSchema = z
  .string()
  .regex(/^\d+(\.\d{1,2})?$/, "El precio debe ser un monto válido")
  .refine((price) => Number(price) > 0, "El precio debe ser mayor a cero");

export const CatalogServiceCreateRequestSchema = z.object({
  name: z.string().min(1, "El nombre es obligatorio"),
  durationMinutes: z.number().int().min(1, "La duración debe ser mayor a cero"),
  price: PriceSchema,
});

export type CatalogServiceCreateRequest = z.infer<typeof CatalogServiceCreateRequestSchema>;

export const CatalogServiceUpdateRequestSchema = CatalogServiceCreateRequestSchema.extend({
  active: z.boolean(),
});

export type CatalogServiceUpdateRequest = z.infer<typeof CatalogServiceUpdateRequestSchema>;

export type CatalogServicePatchRequest = Partial<CatalogServiceUpdateRequest>;
