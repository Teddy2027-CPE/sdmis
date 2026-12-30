import * as zod from 'zod';

const availableVehicleSchema = zod
  .object({
    vehicleId: zod.number().int(),
    radioId: zod.number().int(),
    typeCode: zod.string(),
    stationId: zod.number().int(),
    distanceMeters: zod.number(),
    compatible: zod.boolean(),
  })
  .readonly();

const vehicleIdsSchema = zod.array(zod.number().int()).min(1);

export const availableVehiclesSchema = zod.array(availableVehicleSchema).readonly();
export const proposalValidationSchema = zod.object({
  version: zod.number().int(),
  vehicleIds: vehicleIdsSchema,
});
export const proposalRejectionSchema = zod.object({ version: zod.number().int() });
export const manualDispatchSchema = zod.object({
  incidentId: zod.number().int(),
  incidentVersion: zod.number().int(),
  vehicleIds: vehicleIdsSchema,
});
export const createdInterventionSchema = zod.object({ id: zod.number().int() });

export type AvailableVehicle = zod.infer<typeof availableVehicleSchema>;
