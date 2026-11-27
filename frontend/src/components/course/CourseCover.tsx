import { Box, Typography } from '@mui/material';
import { mediaUrl } from '../../api/client';
import { tokens } from '../../theme/theme';

type Size = number | string;
/** Fixed height, or per breakpoint: { xs: 120, sm: '100%' }. */
type Height = Size | Partial<Record<'xs' | 'sm' | 'md' | 'lg', Size>>;

/** Background tones for generated covers, picked from the course id so a course always keeps its color. */
const TONES = ['#17322B', '#1E6B52', '#2D4A6B', '#5B3F6B', '#6B4A2D', '#2F5D5A'];

/**
 * Course image. Without an uploaded thumbnail, draws a cover from the title's initials,
 * so the catalog never shows empty grey boxes.
 */
export function CourseCover({
  id,
  title,
  thumbnailUrl,
  height = 150,
  radius = 0,
}: {
  id: number;
  title: string;
  thumbnailUrl: string | null;
  height?: Height;
  radius?: number;
}) {
  if (thumbnailUrl) {
    return (
      <Box
        component="img"
        src={mediaUrl(thumbnailUrl)}
        alt=""
        loading="lazy"
        sx={{ display: 'block', width: '100%', height, objectFit: 'cover', borderRadius: `${radius}px` }}
      />
    );
  }
  const initials = title
    .split(/\s+/)
    .filter((word) => word.length > 2)
    .slice(0, 2)
    .map((word) => word[0]!.toUpperCase())
    .join('');
  return (
    <Box
      aria-hidden
      sx={{
        position: 'relative',
        overflow: 'hidden',
        height,
        borderRadius: `${radius}px`,
        bgcolor: TONES[id % TONES.length],
        display: 'flex',
        alignItems: 'flex-end',
        p: 2,
      }}
    >
      <Box
        sx={{
          position: 'absolute',
          right: 18,
          top: 18,
          width: 12,
          height: 12,
          borderRadius: '50%',
          bgcolor: tokens.saffron,
        }}
      />
      <Typography
        sx={{
          fontFamily: '"Bricolage Grotesque", sans-serif',
          fontWeight: 700,
          fontSize: '2.6rem',
          lineHeight: 1,
          color: 'rgba(244,247,246,0.92)',
          letterSpacing: '-0.03em',
        }}
      >
        {initials || title.slice(0, 1).toUpperCase()}
      </Typography>
    </Box>
  );
}
