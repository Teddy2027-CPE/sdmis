import * as zod from 'zod';

export const coordinatesSchema = zod
  .object({
    lat: zod.number().min(-90).max(90),
    lon: zod.number().min(-180).max(180),
  })
  .readonly();

export type Coordinates = zod.infer<typeof coordinatesSchema>;
