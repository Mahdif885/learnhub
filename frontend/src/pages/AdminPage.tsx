import Add from '@mui/icons-material/Add';
import DeleteOutlined from '@mui/icons-material/DeleteOutlined';
import EditOutlined from '@mui/icons-material/EditOutlined';
import SearchIcon from '@mui/icons-material/Search';
import {
  Alert,
  Avatar,
  Box,
  Button,
  IconButton,
  InputAdornment,
  MenuItem,
  Pagination,
  Paper,
  Stack,
  Switch,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tabs,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { catalogApi } from '../api/courses';
import { adminApi } from '../api/dashboard';
import { useAuth } from '../auth/AuthContext';
import { ReviewsModeration } from '../components/admin/ReviewsModeration';
import { ConfirmDialog } from '../components/editor/ConfirmDialog';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDate, plural } from '../lib/format';
import { tokens } from '../theme/theme';
import { ROLE_LABELS, type Role } from '../types';
import type { Category } from '../types/course';

/** Administration: accounts and catalog categories. Platform statistics are on the dashboard. */
export function AdminPage() {
  const [params, setParams] = useSearchParams();
  const requested = params.get('tab');
  const tab = requested === 'categories' || requested === 'reviews' ? requested : 'users';

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Administration
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Gérez les comptes, les catégories du catalogue et les avis publiés.
      </Typography>
      <Tabs
        value={tab}
        onChange={(_, value: string) => setParams(value === 'users' ? {} : { tab: value }, { replace: true })}
        sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}
      >
        <Tab value="users" label="Utilisateurs" />
        <Tab value="categories" label="Catégories" data-testid="tab-categories" />
        <Tab value="reviews" label="Avis" data-testid="tab-reviews" />
      </Tabs>
      {tab === 'users' && <UsersTab />}
      {tab === 'categories' && <CategoriesTab />}
      {tab === 'reviews' && <ReviewsModeration />}
    </Box>
  );
}

function UsersTab() {
  const { user: me } = useAuth();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [role, setRole] = useState('');
  const [page, setPage] = useState(1);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(search.trim());
      setPage(1);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const users = useQuery({
    queryKey: ['admin-users', query, role, page],
    queryFn: () => adminApi.users({ q: query, role, page: page - 1, size: 20 }),
    placeholderData: keepPreviousData,
  });

  const update = useMutation({
    mutationFn: ({ id, change }: { id: number; change: { role?: Role; enabled?: boolean } }) => adminApi.updateUser(id, change),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      void queryClient.invalidateQueries({ queryKey: ['admin-stats'] });
    },
    onError: (e) => setError(parseApiError(e).message),
  });

  return (
    <>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr' }, gap: 2, mb: 2 }} role="search">
        <TextField
          label="Rechercher par nom ou e-mail"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          slotProps={{
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <SearchIcon />
                </InputAdornment>
              ),
            },
          }}
        />
        <TextField
          select
          label="Rôle"
          value={role}
          onChange={(e) => {
            setRole(e.target.value);
            setPage(1);
          }}
        >
          <MenuItem value="">Tous les rôles</MenuItem>
          {(Object.keys(ROLE_LABELS) as Role[]).map((r) => (
            <MenuItem key={r} value={r}>
              {ROLE_LABELS[r]}
            </MenuItem>
          ))}
        </TextField>
      </Box>

      {error && (
        <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>
          {error}
        </Alert>
      )}
      {users.isLoading && <Loading />}
      {users.isError && <ErrorState error={users.error} onRetry={() => users.refetch()} />}

      {users.data && (
        <>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }} aria-live="polite">
            {plural(users.data.totalElements, 'compte')}
          </Typography>
          <TableContainer component={Paper} variant="outlined" sx={{ opacity: users.isPlaceholderData ? 0.6 : 1 }}>
            <Table size="small" aria-label="Comptes">
              <TableHead>
                <TableRow>
                  <TableCell>Utilisateur</TableCell>
                  <TableCell>Rôle</TableCell>
                  <TableCell>Inscrit le</TableCell>
                  <TableCell>Compte actif</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {users.data.content.map((u) => {
                  const self = u.id === me?.id;
                  return (
                    <TableRow key={u.id} data-testid="admin-user-row">
                      <TableCell>
                        <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
                          <Avatar
                            aria-hidden
                            sx={{
                              width: 36,
                              height: 36,
                              fontSize: '0.85rem',
                              bgcolor: u.role === 'ADMIN' ? tokens.saffron : u.role === 'FORMATEUR' ? 'primary.main' : 'action.selected',
                              color: u.role === 'ADMIN' ? tokens.ink : u.role === 'FORMATEUR' ? 'primary.contrastText' : 'text.primary',
                            }}
                          >
                            {u.firstName[0]}
                            {u.lastName[0]}
                          </Avatar>
                          <Box sx={{ minWidth: 0 }}>
                            <Typography variant="body2" sx={{ fontWeight: 600 }}>
                              {u.firstName} {u.lastName} {self && '(vous)'}
                            </Typography>
                            <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
                              {u.email}
                            </Typography>
                          </Box>
                        </Stack>
                      </TableCell>
                      <TableCell>
                        <TextField
                          select
                          size="small"
                          value={u.role}
                          disabled={self || update.isPending}
                          onChange={(e) => update.mutate({ id: u.id, change: { role: e.target.value as Role } })}
                          slotProps={{ htmlInput: { 'aria-label': `Rôle de ${u.firstName} ${u.lastName}` } }}
                          sx={{ minWidth: 170 }}
                        >
                          {(Object.keys(ROLE_LABELS) as Role[]).map((r) => (
                            <MenuItem key={r} value={r}>
                              {ROLE_LABELS[r]}
                            </MenuItem>
                          ))}
                        </TextField>
                      </TableCell>
                      <TableCell>{formatDate(u.createdAt)}</TableCell>
                      <TableCell>
                        <Tooltip title={self ? 'Vous ne pouvez pas désactiver votre propre compte' : u.enabled ? 'Désactiver' : 'Réactiver'}>
                          <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                            <Switch
                              checked={u.enabled}
                              disabled={self || update.isPending}
                              onChange={(e) => update.mutate({ id: u.id, change: { enabled: e.target.checked } })}
                              slotProps={{ input: { 'aria-label': `Compte actif : ${u.firstName} ${u.lastName}` } }}
                            />
                            <Typography variant="body2" color="text.secondary" aria-hidden>
                              {u.enabled ? 'Actif' : 'Désactivé'}
                            </Typography>
                          </Box>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </TableContainer>
          {users.data.totalPages > 1 && (
            <Pagination
              sx={{ mt: 2, display: 'flex', justifyContent: 'center' }}
              count={users.data.totalPages}
              page={page}
              onChange={(_, value) => setPage(value)}
              color="primary"
            />
          )}
          <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
            Un compte désactivé ne peut plus se connecter ; ses inscriptions, notes et certificats sont conservés.
          </Typography>
        </>
      )}
    </>
  );
}

function CategoriesTab() {
  const queryClient = useQueryClient();
  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories });
  const [name, setName] = useState('');
  const [editing, setEditing] = useState<Category | null>(null);
  const [editName, setEditName] = useState('');
  const [deleting, setDeleting] = useState<Category | null>(null);
  const [error, setError] = useState<string | null>(null);

  const refresh = () => {
    setError(null);
    void queryClient.invalidateQueries({ queryKey: ['categories'] });
  };
  const onError = (e: unknown) => setError(parseApiError(e).message);

  const create = useMutation({
    mutationFn: () => adminApi.createCategory(name.trim()),
    onSuccess: () => {
      setName('');
      refresh();
    },
    onError,
  });
  const rename = useMutation({
    mutationFn: () => adminApi.renameCategory(editing!.id, editName.trim()),
    onSuccess: () => {
      setEditing(null);
      refresh();
    },
    onError,
  });
  const remove = useMutation({
    mutationFn: () => adminApi.deleteCategory(deleting!.id),
    onSuccess: () => {
      setDeleting(null);
      refresh();
    },
    onError: (e) => {
      setDeleting(null);
      onError(e);
    },
  });

  return (
    <Box sx={{ maxWidth: 640 }}>
      <Stack
        component="form"
        direction="row"
        spacing={1.5}
        sx={{ mb: 3 }}
        onSubmit={(e) => {
          e.preventDefault();
          if (name.trim()) create.mutate();
        }}
      >
        <TextField
          size="small"
          label="Nouvelle catégorie"
          value={name}
          onChange={(e) => setName(e.target.value)}
          slotProps={{ htmlInput: { maxLength: 100, 'data-testid': 'category-name' } }}
        />
        <Button type="submit" variant="contained" startIcon={<Add />} disabled={!name.trim() || create.isPending} sx={{ flexShrink: 0 }}>
          Ajouter
        </Button>
      </Stack>

      {error && (
        <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>
          {error}
        </Alert>
      )}
      {categories.isLoading && <Loading />}

      <Paper variant="outlined">
        <Stack component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
          {categories.data?.map((c) => (
            <Stack
              component="li"
              key={c.id}
              direction="row"
              spacing={1}
              sx={{ alignItems: 'center', px: 2, py: 1, '&:not(:last-of-type)': { borderBottom: 1, borderColor: 'divider' } }}
            >
              {editing?.id === c.id ? (
                <Stack
                  component="form"
                  direction="row"
                  spacing={1}
                  sx={{ flex: 1 }}
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (editName.trim()) rename.mutate();
                  }}
                >
                  <TextField size="small" autoFocus value={editName} onChange={(e) => setEditName(e.target.value)} />
                  <Button type="submit" disabled={rename.isPending}>
                    Enregistrer
                  </Button>
                  <Button onClick={() => setEditing(null)}>Annuler</Button>
                </Stack>
              ) : (
                <>
                  <Typography sx={{ flex: 1 }}>{c.name}</Typography>
                  <IconButton
                    size="small"
                    aria-label={`Renommer ${c.name}`}
                    onClick={() => {
                      setEditing(c);
                      setEditName(c.name);
                    }}
                  >
                    <EditOutlined fontSize="small" />
                  </IconButton>
                  <IconButton size="small" aria-label={`Supprimer ${c.name}`} onClick={() => setDeleting(c)}>
                    <DeleteOutlined fontSize="small" />
                  </IconButton>
                </>
              )}
            </Stack>
          ))}
        </Stack>
      </Paper>

      <ConfirmDialog
        open={deleting !== null}
        title="Supprimer cette catégorie ?"
        message={`« ${deleting?.name ?? ''} » sera retirée du catalogue. Impossible si des cours l'utilisent encore.`}
        confirmLabel="Supprimer"
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setDeleting(null)}
      />
    </Box>
  );
}
