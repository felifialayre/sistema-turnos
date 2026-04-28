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
  .regex(/^\d+(\.\d{1,2})?$/, "Price must be a valid amount")
  .refine((price) => Number(price) > 0, "Price must be greater than zero");

export const CatalogServiceCreateRequestSchema = z.object({
  name: z.string().min(1, "Name must not be empty"),
  durationMinutes: z.number().int().min(1, "Duration must be greater than zero"),
  price: PriceSchema,
});

export type CatalogServiceCreateRequest = z.infer<typeof CatalogServiceCreateRequestSchema>;

export const CatalogServiceUpdateRequestSchema = CatalogServiceCreateRequestSchema.extend({
  active: z.boolean(),
});

export type CatalogServiceUpdateRequest = z.infer<typeof CatalogServiceUpdateRequestSchema>;

export type CatalogServicePatchRequest = Partial<CatalogServiceUpdateRequest>;
