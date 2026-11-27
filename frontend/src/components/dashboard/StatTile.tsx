import { Paper, Typography } from '@mui/material';
import type { ReactNode } from 'react';

/** One headline number with its label (and an optional detail line). Rendered as a dt/dd pair. */
export function StatTile({ label, value, detail }: { label: string; value: ReactNode; detail?: ReactNode }) {
  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography component="dt" variant="body2" color="text.secondary">
        {label}
      </Typography>
      <Typography
        component="dd"
        sx={{ m: 0, fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '1.9rem', lineHeight: 1.2 }}
      >
        {value}
      </Typography>
      {detail && (
        <Typography component="dd" variant="body2" color="text.secondary" sx={{ m: 0 }}>
          {detail}
        </Typography>
      )}
    </Paper>
  );
}

/** Grid of stat tiles, a definition list for screen readers. */
export function StatGrid({ children, columns = 4 }: { children: ReactNode; columns?: number }) {
  return (
    <Paper
      component="dl"
      elevation={0}
      sx={{
        m: 0,
        bgcolor: 'transparent',
        display: 'grid',
        gridTemplateColumns: { xs: '1fr 1fr', md: `repeat(${columns}, 1fr)` },
        gap: 2,
      }}
    >
      {children}
    </Paper>
  );
}
