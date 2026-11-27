import CheckCircle from '@mui/icons-material/CheckCircle';
import ErrorOutline from '@mui/icons-material/ErrorOutlineOutlined';
import { zodResolver } from '@hookform/resolvers/zod';
import { Alert, Avatar, Box, Button, Chip, Link, Paper, Stack, TextField, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { authApi } from '../../api/auth';
import { parseApiError } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { formatDate } from '../../lib/format';
import { PASSWORD_HINT, passwordSchema } from '../../lib/password';
import { tokens } from '../../theme/theme';
import { ROLE_LABELS, type User } from '../../types';

/** The signed-in user's account: profile, e-mail address status, password. */
export function ProfilePage() {
  const { user } = useAuth();
  if (!user) return null;
  return (
    <Box sx={{ maxWidth: 760 }}>
      <Stack direction="row" spacing={2.5} sx={{ alignItems: 'center', mb: 4 }}>
        <Avatar sx={{ width: 72, height: 72, bgcolor: 'primary.main', fontSize: '1.6rem' }} aria-hidden>
          {user.firstName[0]}
          {user.lastName[0]}
        </Avatar>
        <Box sx={{ minWidth: 0 }}>
          <Typography variant="h2" component="h1" sx={{ overflowWrap: 'anywhere' }}>
            {user.firstName} {user.lastName}
          </Typography>
          <Typography color="text.secondary">
            {ROLE_LABELS[user.role]} · membre depuis le {formatDate(user.createdAt)}
          </Typography>
          {user.role !== 'APPRENANT' && (
            <Link component={RouterLink} to={`/trainers/${user.id}`} sx={{ fontWeight: 600 }} data-testid="public-profile-link">
              Voir ma page publique de formateur
            </Link>
          )}
        </Box>
      </Stack>
      <Stack spacing={3}>
        <ProfileForm user={user} />
        <EmailSection user={user} />
        <PasswordForm />
      </Stack>
    </Box>
  );
}

function Section({ title, description, children }: { title: string; description?: string; children: ReactNode }) {
  const id = `section-${title.replace(/\W+/g, '-').toLowerCase()}`;
  return (
    <Paper variant="outlined" component="section" aria-labelledby={id} sx={{ p: { xs: 2, sm: 3 } }}>
      <Typography variant="h5" component="h2" id={id} sx={{ mb: description ? 0.5 : 2 }}>
        {title}
      </Typography>
      {description && (
        <Typography color="text.secondary" sx={{ mb: 2.5 }}>
          {description}
        </Typography>
      )}
      {children}
    </Paper>
  );
}

const profileSchema = z.object({
  firstName: z.string().trim().min(1, 'Saisissez votre prénom').max(80),
  lastName: z.string().trim().min(1, 'Saisissez votre nom').max(80),
  bio: z.string().max(500, '500 caractères au maximum'),
});
type ProfileValues = z.infer<typeof profileSchema>;

function ProfileForm({ user }: { user: User }) {
  const { setUser } = useAuth();
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const trainer = user.role !== 'APPRENANT';
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<ProfileValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: { firstName: user.firstName, lastName: user.lastName, bio: user.bio ?? '' },
  });

  const onSubmit = async (values: ProfileValues) => {
    setError(null);
    setSaved(false);
    try {
      const updated = await authApi.updateProfile({ ...values, bio: values.bio.trim() || null });
      setUser(updated);
      reset({ firstName: updated.firstName, lastName: updated.lastName, bio: updated.bio ?? '' });
      setSaved(true);
    } catch (e) {
      setError(parseApiError(e).message);
    }
  };

  return (
    <Section title="Informations personnelles">
      <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
        <Stack spacing={2.5}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
            <TextField label="Prénom" autoComplete="given-name" {...register('firstName')} error={Boolean(errors.firstName)} helperText={errors.firstName?.message} />
            <TextField label="Nom" autoComplete="family-name" {...register('lastName')} error={Boolean(errors.lastName)} helperText={errors.lastName?.message} />
          </Box>
          <TextField
            label={trainer ? 'Présentation' : 'À propos de vous (facultatif)'}
            multiline
            minRows={3}
            {...register('bio')}
            error={Boolean(errors.bio)}
            helperText={
              errors.bio?.message ??
              (trainer
                ? 'Affichée sur vos pages de cours et votre page publique de formateur : parcours, spécialités.'
                : '500 caractères au maximum.')
            }
            slotProps={{ htmlInput: { maxLength: 500, 'data-testid': 'profile-bio' } }}
          />
          {error && <Alert severity="error">{error}</Alert>}
          {saved && !isDirty && (
            <Alert severity="success" role="status">
              Profil enregistré.
            </Alert>
          )}
          <Box>
            <Button type="submit" variant="contained" disabled={isSubmitting || !isDirty} data-testid="profile-save">
              Enregistrer
            </Button>
          </Box>
        </Stack>
      </Box>
    </Section>
  );
}

function EmailSection({ user }: { user: User }) {
  const [message, setMessage] = useState<{ ok: boolean; text: string } | null>(null);
  const resend = useMutation({
    mutationFn: authApi.resendVerification,
    onSuccess: () => setMessage({ ok: true, text: `Un nouveau lien a été envoyé à ${user.email}.` }),
    onError: (e) => setMessage({ ok: false, text: parseApiError(e).message }),
  });
  return (
    <Section title="Adresse e-mail" description="Elle sert à vous connecter et à récupérer votre compte.">
      <Stack direction="row" spacing={1.5} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
        <Typography sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>{user.email}</Typography>
        {user.emailVerified ? (
          <Chip size="small" color="success" variant="outlined" icon={<CheckCircle />} label="Confirmée" />
        ) : (
          <Chip
            size="small"
            icon={<ErrorOutline />}
            label="Non confirmée"
            data-testid="email-unverified"
            sx={{ bgcolor: tokens.saffron, color: '#1f1a00', '& .MuiChip-icon': { color: 'inherit' } }}
          />
        )}
      </Stack>
      {!user.emailVerified && (
        <Box sx={{ mt: 2 }}>
          <Typography color="text.secondary" sx={{ mb: 1.5 }}>
            Cliquez sur le lien reçu à l'inscription. Vous ne le trouvez pas ? Regardez dans les courriers indésirables, ou
            demandez-en un nouveau.
          </Typography>
          <Button variant="outlined" onClick={() => resend.mutate()} disabled={resend.isPending} data-testid="resend-verification">
            Renvoyer l'e-mail de confirmation
          </Button>
        </Box>
      )}
      {message && (
        <Alert severity={message.ok ? 'success' : 'error'} sx={{ mt: 2 }} role="status">
          {message.text}
        </Alert>
      )}
    </Section>
  );
}

const passwordFormSchema = z
  .object({ currentPassword: z.string().min(1, 'Saisissez votre mot de passe actuel'), newPassword: passwordSchema, confirm: z.string() })
  .refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Les deux mots de passe ne correspondent pas' });
type PasswordValues = z.infer<typeof passwordFormSchema>;

function PasswordForm() {
  const { applySession } = useAuth();
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PasswordValues>({ resolver: zodResolver(passwordFormSchema) });

  const onSubmit = async (values: PasswordValues) => {
    setError(null);
    setSaved(false);
    try {
      // The server signs out every session and returns a new token for this one
      applySession(await authApi.changePassword(values.currentPassword, values.newPassword));
      reset({ currentPassword: '', newPassword: '', confirm: '' });
      setSaved(true);
    } catch (e) {
      setError(parseApiError(e).message);
    }
  };

  return (
    <Section title="Mot de passe" description="Changer de mot de passe déconnecte vos autres appareils.">
      <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
        <Stack spacing={2.5} sx={{ maxWidth: 420 }}>
          <TextField
            label="Mot de passe actuel"
            type="password"
            autoComplete="current-password"
            {...register('currentPassword')}
            error={Boolean(errors.currentPassword)}
            helperText={errors.currentPassword?.message}
            slotProps={{ htmlInput: { 'data-testid': 'current-password' } }}
          />
          <TextField
            label="Nouveau mot de passe"
            type="password"
            autoComplete="new-password"
            {...register('newPassword')}
            error={Boolean(errors.newPassword)}
            helperText={errors.newPassword?.message ?? PASSWORD_HINT}
            slotProps={{ htmlInput: { 'data-testid': 'new-password' } }}
          />
          <TextField
            label="Confirmez le nouveau mot de passe"
            type="password"
            autoComplete="new-password"
            {...register('confirm')}
            error={Boolean(errors.confirm)}
            helperText={errors.confirm?.message}
            slotProps={{ htmlInput: { 'data-testid': 'confirm-password' } }}
          />
          {error && <Alert severity="error">{error}</Alert>}
          {saved && (
            <Alert severity="success" role="status">
              Mot de passe modifié. Vos autres sessions ont été déconnectées.
            </Alert>
          )}
          <Box>
            <Button type="submit" variant="contained" disabled={isSubmitting} data-testid="password-save">
              Changer le mot de passe
            </Button>
          </Box>
        </Stack>
      </Box>
    </Section>
  );
}
