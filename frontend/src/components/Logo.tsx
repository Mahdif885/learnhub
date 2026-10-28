import { Box, Typography } from '@mui/material';

/** Wordmark: an "L" block and a saffron dot, the dot standing for a reached milestone. */
export function Logo({ inverted = false }: { inverted?: boolean }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.25 }}>
      <Box
        component="svg"
        viewBox="0 0 32 32"
        aria-hidden
        sx={{ width: 30, height: 30, flexShrink: 0 }}
      >
        <rect width="32" height="32" rx="7" fill={inverted ? '#F4F7F6' : '#17322B'} />
        <path d="M8 22V10h3v9.5h6V22z" fill={inverted ? '#17322B' : '#F4F7F6'} />
        <circle cx="22.5" cy="11.5" r="3" fill="#E8B23A" />
      </Box>
      <Typography
        component="span"
        sx={{
          fontFamily: '"Bricolage Grotesque", sans-serif',
          fontWeight: 700,
          fontSize: '1.2rem',
          color: inverted ? '#F4F7F6' : 'text.primary',
        }}
      >
        LearnHub
      </Typography>
    </Box>
  );
}
