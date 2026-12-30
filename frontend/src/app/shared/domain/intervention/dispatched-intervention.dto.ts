import * as zod from 'zod';
import { knownAssignmentStatuses } from './assignment-status';

const optionalInstantSchema = zod.iso
  .datetime()
  .transform((date) => new Date(date))
  .nullable();

const assignedVehicleSchema = zod
  .object({
    vehicleId: zod.number().int(),
    radioId: zod.number().int(),
    typeCode: zod.string(),
    stationId: zod.number().int(),
    status: zod.enum(knownAssignmentStatuses).or(zod.string()),
    departedAt: optionalInstantSchema,
    arrivedAt: optionalInstantSchema,
    workCompletedAt: optionalInstantSchema,
    returnedAt: optionalInstantSchema,
  })
  .readonly();

const dispatchedInterventionSchema = zod
  .object({
    id: zod.number().int(),
    incidentId: zod.number().int(),
    status: zod
      .enum(['DISPATCHED', 'IN_PROGRESS', 'ON_SITE', 'COMPLETED', 'CANCELLED'])
      .or(zod.string()),
    validatedAt: zod.iso.datetime().transform((date) => new Date(date)),
    vehicles: zod.array(assignedVehicleSchema).readonly(),
    version: zod.number().int(),
  })
  .readonly();

export const dispatchedInterventionsSchema = zod.array(dispatchedInterventionSchema).readonly();

export type AssignedVehicle = zod.infer<typeof assignedVehicleSchema>;
export type DispatchedIntervention = zod.infer<typeof dispatchedInterventionSchema>;
