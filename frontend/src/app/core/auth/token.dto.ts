import * as zod from 'zod';

export const tokenSchema = zod.object({
  given_name: zod.string().default(''),
  family_name: zod.string().default(''),
  preferred_username: zod.string(),
  realm_access: zod.object({ roles: zod.array(zod.string()) }).default({ roles: [] }),
});

export type Token = zod.infer<typeof tokenSchema>;
