import * as zod from 'zod';

export const maxEndingTextLength = 2000;

const incidentTypeSchema = zod.object({
  code: zod.string(),
  label: zod.string(),
  icon: zod.string(),
});

const requiredVehiclesSchema = zod.object({
  severity: zod.number().int(),
  vehicleTypeCode: zod.string(),
  quantity: zod.number().int().positive(),
});

const reportableIncidentTypeSchema = incidentTypeSchema.extend({
  requiredVehicles: zod.array(requiredVehiclesSchema),
});

const positionSchema = zod.object({
  lat: zod.number().min(-90).max(90),
  lon: zod.number().min(-180).max(180),
});

export const incidentSchema = zod.object({
  id: zod.number().int(),
  type: incidentTypeSchema,
  severity: zod.number().int(),
  status: zod
    .enum(['REPORTED', 'AWAITING_VALIDATION', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'CANCELLED'])
    .or(zod.string()),
  position: positionSchema,
  address: zod.string().nullable(),
  description: zod.string().nullable(),
  reportedAt: zod.iso.datetime(),
  version: zod.number().int(),
});

export const incidentReportSchema = zod.object({
  typeCode: zod.string().min(1),
  severity: zod.number().int().min(1).max(3),
  position: positionSchema,
  description: zod.string().max(2000).optional(),
});

export const incidentMessageSchema = zod.object({
  type: zod.literal('INCIDENT_CHANGED'),
  incidentId: zod.number().int(),
});

export const incidentClosureSchema = zod.object({
  version: zod.number().int(),
  note: zod.string().max(maxEndingTextLength).optional(),
});
export const incidentCancellationSchema = zod.object({
  version: zod.number().int(),
  reason: zod.string().min(1).max(maxEndingTextLength),
});

export const incidentFilterSchema = zod.object({ status: zod.literal('OPEN') });
export const incidentsSchema = zod.array(incidentSchema);
export const reportableIncidentTypesSchema = zod.array(reportableIncidentTypeSchema);

export type Position = zod.infer<typeof positionSchema>;
export type RequiredVehicles = zod.infer<typeof requiredVehiclesSchema>;
export type ReportableIncidentType = zod.infer<typeof reportableIncidentTypeSchema>;
export type Incident = zod.infer<typeof incidentSchema>;
export type IncidentReport = zod.infer<typeof incidentReportSchema>;
