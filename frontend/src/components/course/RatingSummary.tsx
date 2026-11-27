import { Rating, Stack, Typography } from '@mui/material';
import { tokens } from '../../theme/theme';

const one = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 1 });

/** "★★★★☆ 4,3 (12 avis)", or "Nouveau" before the first review. */
export function RatingSummary({ average, count, size = 'small' }: { average: number | null; count: number; size?: 'small' | 'medium' }) {
  if (average === null || count === 0) {
    return (
      <Typography variant="body2" color="text.secondary">
        Pas encore d'avis
      </Typography>
    );
  }
  const label = `Note moyenne ${one.format(average)} sur 5, ${count} avis`;
  return (
    <Stack direction="row" spacing={0.75} sx={{ alignItems: 'center' }} aria-label={label} role="img">
      <Typography sx={{ fontWeight: 700, fontSize: size === 'small' ? '0.95rem' : '1.1rem' }} aria-hidden>
        {one.format(average)}
      </Typography>
      <Rating
        value={average}
        precision={0.1}
        readOnly
        size={size}
        aria-hidden
        sx={{ '& .MuiRating-iconFilled': { color: tokens.saffron } }}
      />
      <Typography variant="body2" color="text.secondary" aria-hidden>
        ({count} avis)
      </Typography>
    </Stack>
  );
}
