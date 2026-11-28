import { useTranslation } from 'react-i18next';
import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Box,
  Button,
  FormControl,
  FormControlLabel,
  FormLabel,
  Link,
  Radio,
  RadioGroup,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { parseApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';

const schema = z.object({
  firstName: z.string().trim().min(1, 'Saisissez votre prénom').max(80),
  lastName: z.string().trim().min(1, 'Saisissez votre nom').max(80),
  email: z.email('Saisissez une adresse e-mail valide'),
  password: z
    .string()
    .min(8, 'Au moins 8 caractères')
    .regex(/^(?=.*[A-Za-z])(?=.*\d).+$/, 'Au moins une lettre et un chiffre'),
  role: z.enum(['APPRENANT', 'FORMATEUR']),
});
type FormValues = z.infer<typeof schema>;

export function RegisterPage() {
  const { t } = useTranslation();
  const { register: signUp } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const {
    register,
    control,
    handleSubmit,
    setError: setFieldError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { role: 'APPRENANT' },
  });

  const onSubmit = async (values: FormValues) => {
    setError(null);
    try {
      const user = await signUp(values);
      if (user) navigate('/', { replace: true });
      // The address must be confirmed before the first login
      else navigate('/check-email', { replace: true, state: { email: values.email } });
    } catch (e) {
      const { message, fieldErrors } = parseApiError(e);
      Object.entries(fieldErrors).forEach(([field, msg]) => {
        if (field in values) setFieldError(field as keyof FormValues, { message: msg });
      });
      setError(message);
    }
  };

  return (
    <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        {t("Créer un compte")}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4 }}>
        {t("Gratuit, et prêt en moins d'une minute.")}
      </Typography>

      <Stack spacing={2.5}>
        {error && <Alert severity="error">{error}</Alert>}

        <FormControl>
          <FormLabel id="role-label" sx={{ mb: 0.5 }}>
            {t("Je souhaite")}
          </FormLabel>
          <Controller
            name="role"
            control={control}
            render={({ field }) => (
              <RadioGroup row aria-labelledby="role-label" {...field}>
                <FormControlLabel
                  value="APPRENANT"
                  data-testid="register-role-apprenant"
                  control={<Radio />}
                  label={t("Suivre des cours")}
                />
                <FormControlLabel
                  value="FORMATEUR"
                  data-testid="register-role-formateur"
                  control={<Radio />}
                  label={t("Enseigner")}
                />
              </RadioGroup>
            )}
          />
        </FormControl>

        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
          <TextField
            label={t("Prénom")}
            autoComplete="given-name"
            {...register('firstName')}
            error={Boolean(errors.firstName)}
            helperText={errors.firstName?.message && t(errors.firstName.message)}
            slotProps={{ htmlInput: { 'data-testid': 'register-firstname' } }}
          />
          <TextField
            label={t("Nom")}
            autoComplete="family-name"
            {...register('lastName')}
            error={Boolean(errors.lastName)}
            helperText={errors.lastName?.message && t(errors.lastName.message)}
            slotProps={{ htmlInput: { 'data-testid': 'register-lastname' } }}
          />
        </Box>
        <TextField
          label={t("Adresse e-mail")}
          type="email"
          autoComplete="email"
          {...register('email')}
          error={Boolean(errors.email)}
          helperText={errors.email?.message && t(errors.email.message)}
          slotProps={{ htmlInput: { 'data-testid': 'register-email' } }}
        />
        <TextField
          label={t("Mot de passe")}
          type="password"
          autoComplete="new-password"
          {...register('password')}
          error={Boolean(errors.password)}
          helperText={errors.password?.message ? t(errors.password.message) : t('8 caractères minimum, avec une lettre et un chiffre')}
          slotProps={{ htmlInput: { 'data-testid': 'register-password' } }}
        />
        <Button type="submit" variant="contained" size="large" disabled={isSubmitting} data-testid="register-submit">
          {isSubmitting ? t('Création du compte…') : t('Créer mon compte')}
        </Button>
      </Stack>

      <Typography sx={{ mt: 3 }} color="text.secondary">
        {t("Déjà inscrit ?")}{' '}
        <Link component={RouterLink} to="/login" sx={{ fontWeight: 600 }}>
          {t("Se connecter")}
        </Link>
      </Typography>
    </Box>
  );
}
