import * as zod from 'zod';

const unansweredOrderSchema = zod
  .object({
    vehicleId: zod.number().int(),
    radioId: zod.number().int(),
    typeCode: zod.string(),
    incidentId: zod.number().int(),
    orderType: zod.enum(['MISSION_ORDER', 'CANCELLATION']),
  })
  .readonly();

export const vehicleOrderFilterSchema = zod.object({ status: zod.literal('FAILED') });
export const unansweredOrdersSchema = zod.array(unansweredOrderSchema).readonly();

export type UnansweredOrder = zod.infer<typeof unansweredOrderSchema>;
