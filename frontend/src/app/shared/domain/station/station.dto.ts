import * as zod from 'zod';
import { coordinatesSchema } from '../geography/coordinates.dto';

const stationSchema = zod
  .object({
    id: zod.number(),
    name: zod.string(),
    address: zod.string(),
    position: coordinatesSchema,
  })
  .readonly();

export const stationsSchema = zod.array(stationSchema).readonly();

export type Station = zod.infer<typeof stationSchema>;
