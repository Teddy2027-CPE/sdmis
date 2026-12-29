import { HttpErrorResponse } from '@angular/common/http';
import * as zod from 'zod';

const problemSchema = zod.object({
  title: zod.string(),
  status: zod.number(),
  detail: zod.string().optional(),
  code: zod.string(),
});

export type Problem = zod.infer<typeof problemSchema>;

export function readProblem(error: unknown): Problem | null {
  if (!(error instanceof HttpErrorResponse)) {
    return null;
  }
  return problemSchema.safeParse(error.error).data ?? null;
}
