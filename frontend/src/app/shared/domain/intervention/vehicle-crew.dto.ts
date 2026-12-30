import * as zod from 'zod';

const vehicleCrewSchema = zod
  .object({
    assignmentId: zod.number().int(),
    incidentId: zod.number().int(),
    radioId: zod.number().int(),
    typeCode: zod.string(),
    departed: zod.boolean(),
    minimumSize: zod.number().int(),
    alertRound: zod.number().int(),
    complete: zod.boolean(),
    pendingAlertCount: zod.number().int(),
    missingFirefighterCount: zod.number().int(),
    members: zod
      .array(
        zod
          .object({
            firefighterId: zod.number().int(),
            firstName: zod.string(),
            lastName: zod.string(),
          })
          .readonly(),
      )
      .readonly(),
  })
  .readonly();

export const vehicleCrewFilterSchema = zod.object({ status: zod.literal('ACTIVE') });
export const vehicleCrewsSchema = zod.array(vehicleCrewSchema).readonly();
export const alertRoundSchema = zod.object({ alertRound: zod.number().int() });

export type VehicleCrew = zod.infer<typeof vehicleCrewSchema>;
