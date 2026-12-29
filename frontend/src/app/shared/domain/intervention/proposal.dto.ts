import * as zod from 'zod';

const proposedVehicleSchema = zod
  .object({
    vehicleId: zod.number().int(),
    radioId: zod.number().int(),
    typeCode: zod.string(),
    stationId: zod.number().int(),
    distanceMeters: zod.number().nullable(),
  })
  .readonly();

const missingVehiclesSchema = zod
  .object({
    vehicleTypeCode: zod.string(),
    quantity: zod.number().int().positive(),
  })
  .readonly();

const proposalSchema = zod
  .object({
    id: zod.number().int(),
    incidentId: zod.number().int(),
    firefighterCount: zod.number().int(),
    vehicles: zod.array(proposedVehicleSchema).readonly(),
    missingVehicles: zod.array(missingVehiclesSchema).readonly(),
    version: zod.number().int(),
  })
  .readonly();

export const interventionFilterSchema = zod.object({ status: zod.literal('PROPOSED') });
export const proposalsSchema = zod.array(proposalSchema).readonly();
export const interventionMessageSchema = zod.object({
  type: zod.literal('INTERVENTION_CHANGED'),
  interventionId: zod.number().int(),
  incidentId: zod.number().int(),
});

export type Proposal = zod.infer<typeof proposalSchema>;
