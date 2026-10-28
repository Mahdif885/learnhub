import { Box, Button, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';

function ErrorView({ title, text }: { title: string; text: string }) {
  return (
    <Box sx={{ maxWidth: 520, py: 6 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1.5 }}>
        {title}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        {text}
      </Typography>
      <Button component={RouterLink} to="/" variant="contained">
        Retour au tableau de bord
      </Button>
    </Box>
  );
}

export function NotFoundPage() {
  return <ErrorView title="Page introuvable" text="Cette adresse ne correspond à aucune page. Vérifiez le lien ou repartez du tableau de bord." />;
}

export function ForbiddenPage() {
  return <ErrorView title="Accès réservé" text="Cette page est réservée à un autre type de compte." />;
}
