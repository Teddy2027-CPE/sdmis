import * as zod from 'zod';

export interface OutgoingDto<Value, Content> {
  readonly schema: zod.ZodType<Content, Value>;
  readonly value: Value;
}

export class InvalidDtoError extends Error {
  constructor(source: string, cause: zod.ZodError) {
    super(`Invalid data for ${source}\n${zod.prettifyError(cause)}`, { cause });
    this.name = 'InvalidDtoError';
  }
}

export const emptySchema = zod.null();

export function parseDto<Content>(
  schema: zod.ZodType<Content>,
  value: unknown,
  source: string,
): Content {
  const result = schema.safeParse(value);
  if (!result.success) {
    throw new InvalidDtoError(source, result.error);
  }
  return result.data;
}
