import { z } from 'zod';

/** Same rule as the server: 8 characters or more, with a letter and a digit. */
export const passwordSchema = z
  .string()
  .min(8, 'Au moins 8 caractères')
  .regex(/^(?=.*[A-Za-z])(?=.*\d).+$/, 'Au moins une lettre et un chiffre');

export const PASSWORD_HINT = '8 caractères minimum, avec une lettre et un chiffre';
