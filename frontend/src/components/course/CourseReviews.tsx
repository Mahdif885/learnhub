import { Alert, Avatar, Box, Button, LinearProgress, Link, Paper, Rating, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useLocation } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { reviewApi } from '../../api/reviews';
import { useAuth } from '../../auth/AuthContext';
import { formatDate } from '../../lib/format';
import { tokens } from '../../theme/theme';
import type { Review } from '../../types/course';
import { ConfirmDialog } from '../editor/ConfirmDialog';
import { ErrorState, Loading } from '../QueryState';

const one = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 1 });
const LABELS: Record<number, string> = { 1: 'Décevant', 2: 'Moyen', 3: 'Bien', 4: 'Très bien', 5: 'Excellent' };
const starSx = { '& .MuiRating-iconFilled': { color: tokens.saffron } };

/** Ratings of a course: summary, distribution, my review, latest reviews. */
export function CourseReviews({ courseId, slug }: { courseId: number; slug: string }) {
  const { user } = useAuth();
  const location = useLocation();
  const reviews = useQuery({ queryKey: ['reviews', courseId], queryFn: () => reviewApi.list(courseId) });

  if (reviews.isLoading) return <Loading label="Chargement des avis" />;
  if (reviews.isError) return <ErrorState error={reviews.error} onRetry={() => reviews.refetch()} />;
  if (!reviews.data) return null;
  const data = reviews.data;
  const others = data.items.filter((r) => !r.mine);

  return (
    <Box>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '200px 1fr' }, gap: 3, alignItems: 'center', mb: 3 }}>
        <Box>
          <Typography sx={{ fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '3rem', lineHeight: 1 }}>
            {data.average === null ? '–' : one.format(data.average)}
          </Typography>
          <Rating value={data.average ?? 0} precision={0.1} readOnly sx={starSx} aria-hidden />
          <Typography color="text.secondary" data-testid="review-count">
            {data.count === 0 ? "Pas encore d'avis" : `${data.count} avis`}
          </Typography>
        </Box>
        <Stack spacing={0.75} aria-label="Répartition des notes" role="list">
          {[5, 4, 3, 2, 1].map((stars) => {
            const n = data.distribution[stars - 1] ?? 0;
            const share = data.count ? (n / data.count) * 100 : 0;
            return (
              <Stack key={stars} direction="row" spacing={1.5} sx={{ alignItems: 'center' }} role="listitem" aria-label={`${stars} étoiles : ${n} avis`}>
                <Typography variant="body2" sx={{ width: 64 }} aria-hidden>
                  {stars} étoile{stars > 1 ? 's' : ''}
                </Typography>
                <LinearProgress
                  variant="determinate"
                  value={share}
                  aria-hidden
                  sx={{ flex: 1, bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
                />
                <Typography variant="body2" color="text.secondary" sx={{ width: 28, textAlign: 'right' }} aria-hidden>
                  {n}
                </Typography>
              </Stack>
            );
          })}
        </Stack>
      </Box>

      {user && (data.canReview || data.mine) ? (
        <MyReview courseId={courseId} mine={data.mine} />
      ) : user && data.reason ? (
        <Alert severity="info" sx={{ mb: 3 }}>
          {data.reason}
        </Alert>
      ) : !user ? (
        <Typography color="text.secondary" sx={{ mb: 3 }}>
          <Link component={RouterLink} to="/login" state={{ from: location.pathname }}>
            Connectez-vous
          </Link>{' '}
          et suivez ce cours pour donner votre avis.
        </Typography>
      ) : null}

      {others.length === 0 && data.count === 0 ? (
        <Typography color="text.secondary">Soyez le premier à donner votre avis sur ce cours.</Typography>
      ) : (
        <Stack component="ul" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="review-list" key={slug}>
          {others.map((r) => (
            <ReviewItem key={r.id} review={r} />
          ))}
        </Stack>
      )}
    </Box>
  );
}

function ReviewItem({ review }: { review: Review }) {
  return (
    <Box component="li" sx={{ display: 'flex', gap: 1.5 }}>
      <Avatar sx={{ bgcolor: 'primary.main', width: 36, height: 36, fontSize: '0.9rem' }} aria-hidden>
        {review.authorName[0]}
      </Avatar>
      <Box sx={{ minWidth: 0 }}>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
          <Typography sx={{ fontWeight: 600 }}>{review.authorName}</Typography>
          <Rating value={review.rating} readOnly size="small" sx={starSx} aria-label={`${review.rating} sur 5`} />
          <Typography variant="body2" color="text.secondary">
            {formatDate(review.updatedAt)}
          </Typography>
        </Stack>
        {review.comment && <Typography sx={{ mt: 0.5, whiteSpace: 'pre-line', overflowWrap: 'anywhere' }}>{review.comment}</Typography>}
      </Box>
    </Box>
  );
}

function MyReview({ courseId, mine }: { courseId: number; mine: Review | null }) {
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState(mine === null);
  const [rating, setRating] = useState<number | null>(mine?.rating ?? null);
  const [comment, setComment] = useState(mine?.comment ?? '');
  const [error, setError] = useState<string | null>(null);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: ['reviews', courseId] });
    await queryClient.invalidateQueries({ queryKey: ['course'] });
  };
  const save = useMutation({
    mutationFn: () => reviewApi.save(courseId, rating!, comment),
    onSuccess: async () => {
      setError(null);
      setEditing(false);
      await refresh();
    },
    onError: (e) => setError(parseApiError(e).message),
  });
  const remove = useMutation({
    mutationFn: () => reviewApi.remove(courseId),
    onSuccess: async () => {
      setConfirmDelete(false);
      setRating(null);
      setComment('');
      setEditing(true);
      await refresh();
    },
  });

  if (mine && !editing) {
    return (
      <Paper variant="outlined" sx={{ p: 2, mb: 3, borderColor: tokens.saffron }} data-testid="my-review">
        <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
          Votre avis
        </Typography>
        <ReviewItem review={mine} />
        <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
          <Button size="small" onClick={() => setEditing(true)}>
            Modifier
          </Button>
          <Button size="small" color="error" onClick={() => setConfirmDelete(true)}>
            Supprimer
          </Button>
        </Stack>
        <ConfirmDialog
          open={confirmDelete}
          title="Supprimer votre avis ?"
          message="Votre note et votre commentaire seront retirés de ce cours."
          confirmLabel="Supprimer"
          pending={remove.isPending}
          onConfirm={() => remove.mutate()}
          onClose={() => setConfirmDelete(false)}
        />
      </Paper>
    );
  }

  return (
    <Paper
      variant="outlined"
      component="form"
      sx={{ p: 2.5, mb: 3 }}
      onSubmit={(e) => {
        e.preventDefault();
        if (rating) save.mutate();
      }}
    >
      <Typography variant="h5" component="h3" sx={{ mb: 1 }} id="my-review-title">
        {mine ? 'Modifier votre avis' : 'Donnez votre avis'}
      </Typography>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', mb: 1.5 }}>
        <Rating
          name="my-rating"
          value={rating}
          onChange={(_, value) => setRating(value)}
          size="large"
          sx={starSx}
          data-testid="review-rating"
          getLabelText={(value) => `${value} étoile${value > 1 ? 's' : ''}, ${LABELS[value]}`}
        />
        <Typography color="text.secondary">{rating ? LABELS[rating] : 'Choisissez une note'}</Typography>
      </Stack>
      <TextField
        label="Votre commentaire (facultatif)"
        multiline
        minRows={3}
        value={comment}
        onChange={(e) => setComment(e.target.value)}
        helperText="Qu'avez-vous appris ? À qui recommanderiez-vous ce cours ?"
        slotProps={{ htmlInput: { maxLength: 1000, 'data-testid': 'review-comment' } }}
      />
      {error && (
        <Alert severity="error" sx={{ mt: 1.5 }}>
          {error}
        </Alert>
      )}
      <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
        <Button type="submit" variant="contained" disabled={!rating || save.isPending} data-testid="review-submit">
          {mine ? 'Enregistrer' : 'Publier mon avis'}
        </Button>
        {mine && (
          <Button
            onClick={() => {
              setRating(mine.rating);
              setComment(mine.comment ?? '');
              setEditing(false);
            }}
          >
            Annuler
          </Button>
        )}
      </Stack>
    </Paper>
  );
}
