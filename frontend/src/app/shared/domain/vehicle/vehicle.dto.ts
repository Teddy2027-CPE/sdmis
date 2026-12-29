import * as zod from 'zod';
import { coordinatesSchema } from '../geography/coordinates.dto';
import { knownVehicleStatuses } from './vehicle-status';

const vehicleStatusSchema = zod.enum(knownVehicleStatuses).or(zod.string());

const vehiclePositionSchema = zod
  .object({
    coordinates: coordinatesSchema,
    speedKmh: zod.number(),
    headingDeg: zod.number(),
    recordedAt: zod.iso.datetime().transform((date) => new Date(date)),
  })
  .readonly();

const vehicleSchema = zod
  .object({
    id: zod.number(),
    radioId: zod.number(),
    typeCode: zod.string(),
    stationId: zod.number(),
    status: vehicleStatusSchema,
    version: zod.number(),
    lastPosition: vehiclePositionSchema.nullable(),
  })
  .readonly();

export const vehiclesSchema = zod.array(vehicleSchema).readonly();

export const vehicleMessageSchema = zod.discriminatedUnion('type', [
  zod.object({
    type: zod.literal('VEHICLE_MOVED'),
    vehicleId: zod.number(),
    ...vehiclePositionSchema.unwrap().shape,
  }),
  zod.object({
    type: zod.literal('VEHICLE_STATUS_CHANGED'),
    vehicleId: zod.number(),
    status: vehicleStatusSchema,
    version: zod.number(),
  }),
]);

export type Vehicle = zod.infer<typeof vehicleSchema>;
export type VehicleMessage = zod.infer<typeof vehicleMessageSchema>;
