import { Box, Paper, Typography } from '@mui/material';

/**
 * Scaffold for a page whose feature is built in a later branch.
 * Lists what the page will contain so the route map is reviewable from day one.
 * Replace it with the real page when the feature lands.
 */
export function PlannedFeature({
  title,
  intro,
  contents,
  branch,
}: {
  title: string;
  intro: string;
  contents: string[];
  branch: string;
}) {
  return (
    <Box sx={{ maxWidth: 760 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        {title}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        {intro}
      </Typography>
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h5" component="h2" sx={{ mb: 1.5 }}>
          Contenu prévu
        </Typography>
        <Box component="ul" sx={{ m: 0, pl: 2.5, '& li': { mb: 0.75 } }}>
          {contents.map((item) => (
            <li key={item}>
              <Typography>{item}</Typography>
            </li>
          ))}
        </Box>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
          Développé dans la branche <code>{branch}</code>.
        </Typography>
      </Paper>
    </Box>
  );
}
