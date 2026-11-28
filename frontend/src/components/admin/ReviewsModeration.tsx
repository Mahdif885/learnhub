import SearchIcon from '@mui/icons-material/Search';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  InputAdornment,
  Link,
  MenuItem,
  Pagination,
  Paper,
  Rating,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { moderationApi } from '../../api/extras';
import { formatDateTime, formatRelative, plural } from '../../lib/format';
import { tokens } from '../../theme/theme';
import type { AdminReview } from '../../types/extras';
import { ErrorState, Loading } from '../QueryState';

const REASONS = ['Hors sujet', 'Propos injurieux ou irrespectueux', 'Spam ou publicité', 'Données personnelles', 'Autre'];

/** Every review on the platform, newest first, with the means to remove one; its author is told why. */
export function ReviewsModeration() {
  const [search, setSearch] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(1);
  const [removing, setRemoving] = useState<AdminReview | null>(null);
  const [done, setDone] = useState<string | null>(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(search.trim());
      setPage(1);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const reviews = useQuery({
    queryKey: ['admin-reviews', query, page],
    queryFn: () => moderationApi.reviews(query, page - 1),
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <TextField
        label="Rechercher dans les avis, les cours ou les auteurs"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        fullWidth
        sx={{ mb: 2 }}
        role="search"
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
      {done && (
        <Alert severity="success" role="status" sx={{ mb: 2 }} onClose={() => setDone(null)}>
          {done}
        </Alert>
      )}
      {reviews.isLoading && <Loading />}
      {reviews.isError && <ErrorState error={reviews.error} onRetry={() => reviews.refetch()} />}
      {reviews.data && (
        <>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }} aria-live="polite">
            {plural(reviews.data.totalElements, 'avis', 'avis')}
          </Typography>
          <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="moderation-list">
            {reviews.data.content.map((r) => (
              <Paper component="li" variant="outlined" key={r.id} sx={{ p: { xs: 2, sm: 2.5 } }}>
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'space-between' }}>
                  <Box sx={{ minWidth: 0 }}>
                    <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap', mb: 0.5 }}>
                      <Rating value={r.rating} readOnly size="small" sx={{ '& .MuiRating-iconFilled': { color: tokens.saffron } }} aria-label={`${r.rating} sur 5`} />
                      <Link component={RouterLink} to={`/catalog/${r.courseSlug}#avis`} sx={{ fontWeight: 600 }}>
                        {r.courseTitle}
                      </Link>
                    </Stack>
                    <Typography sx={{ overflowWrap: 'anywhere', whiteSpace: 'pre-line' }} color={r.comment ? 'text.primary' : 'text.secondary'}>
                      {r.comment ?? 'Note sans commentaire'}
                    </Typography>
                    <Typography variant="body2" color="text.secondary" sx={{ mt: 0.75, overflowWrap: 'anywhere' }}>
                      {r.authorName} ({r.authorEmail}) · <span title={formatDateTime(r.updatedAt)}>{formatRelative(r.updatedAt)}</span>
                    </Typography>
                  </Box>
                  <Box sx={{ flexShrink: 0 }}>
                    <Button color="error" variant="outlined" size="small" onClick={() => setRemoving(r)}>
                      Retirer
                    </Button>
                  </Box>
                </Stack>
              </Paper>
            ))}
          </Stack>
          {reviews.data.content.length === 0 && <Typography color="text.secondary">Aucun avis ne correspond.</Typography>}
          {reviews.data.totalPages > 1 && (
            <Pagination count={reviews.data.totalPages} page={page} onChange={(_, p) => setPage(p)} sx={{ mt: 2 }} />
          )}
        </>
      )}
      {removing && (
        <RemoveDialog
          review={removing}
          onClose={() => setRemoving(null)}
          onDone={() => {
            setDone(`L'avis de ${removing.authorName} a été retiré et son auteur prévenu.`);
            setRemoving(null);
          }}
        />
      )}
    </>
  );
}

function RemoveDialog({ review, onClose, onDone }: { review: AdminReview; onClose: () => void; onDone: () => void }) {
  const queryClient = useQueryClient();
  const [reason, setReason] = useState(REASONS[0]!);
  const [detail, setDetail] = useState('');
  const remove = useMutation({
    mutationFn: () => moderationApi.removeReview(review.id, reason === 'Autre' ? detail.trim() : `${reason}${detail.trim() ? ` : ${detail.trim()}` : ''}`),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['admin-reviews'] });
      onDone();
    },
  });
  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="sm" aria-labelledby="remove-review-title">
      <DialogTitle id="remove-review-title">Retirer cet avis ?</DialogTitle>
      <DialogContent>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          L'avis de {review.authorName} sur « {review.courseTitle} » sera supprimé et la note du cours recalculée. Son auteur
          reçoit une notification avec le motif.
        </Typography>
        <Stack spacing={2}>
          <TextField select label="Motif" value={reason} onChange={(e) => setReason(e.target.value)}>
            {REASONS.map((r) => (
              <MenuItem key={r} value={r}>
                {r}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            label={reason === 'Autre' ? 'Précisez le motif' : 'Précision (facultatif)'}
            value={detail}
            onChange={(e) => setDetail(e.target.value)}
            slotProps={{ htmlInput: { maxLength: 200 } }}
          />
          {remove.isError && <Alert severity="error">{parseApiError(remove.error).message}</Alert>}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Annuler</Button>
        <Button color="error" variant="contained" onClick={() => remove.mutate()} disabled={remove.isPending || (reason === 'Autre' && !detail.trim())}>
          Retirer l'avis
        </Button>
      </DialogActions>
    </Dialog>
  );
}
