import { useTranslation } from 'react-i18next';
import ExpandMore from '@mui/icons-material/ExpandMore';
import { Accordion, AccordionDetails, AccordionSummary, Box, Typography } from '@mui/material';

const QUESTIONS: { q: string; a: string }[] = [
  {
    q: 'Les cours sont-ils gratuits ?',
    a: "Beaucoup le sont : inscrivez-vous et commencez tout de suite. Les cours payants s'achètent une fois, avec un accès à vie, ou sont inclus dans l'abonnement Premium. Les leçons marquées « Aperçu gratuit » se consultent sans inscription.",
  },
  {
    q: 'Comment fonctionne Premium ?',
    a: "Premium ouvre tous les cours payants pour un prix mensuel. Il est sans engagement : arrêtez le renouvellement depuis la page Premium, il reste actif jusqu'à la fin du mois payé. Votre progression est conservée.",
  },
  {
    q: 'Est-ce que j’obtiens un certificat ?',
    a: "Oui. Quand vous terminez un cours à 100 %, un certificat PDF est délivré automatiquement, avec un code unique et un QR code. Un employeur peut le vérifier en ligne, et vous pouvez l'ajouter à votre profil LinkedIn en un clic.",
  },
  {
    q: 'Je bloque sur une leçon : à qui demander ?',
    a: "Sous chaque leçon, posez votre question : le formateur et les autres apprenants vous répondent, et vous êtes prévenu en direct. Le tuteur IA répond aussi à toute heure à partir du contenu du cours.",
  },
  {
    q: 'Le tuteur IA donne-t-il les réponses des quiz ?',
    a: "Non. Il explique les notions du cours, donne des exemples et vous aide à comprendre, mais il ne voit pas les quiz et il est désactivé pendant que vous en passez un.",
  },
  {
    q: 'Comment devenir formateur ?',
    a: "Créez un compte en choisissant « Enseigner ». Vous construisez vos cours (vidéos, PDF, textes, quiz), fixez un prix ou les laissez gratuits, et suivez la progression de vos apprenants en temps réel.",
  },
  {
    q: 'Mes données sont-elles protégées ?',
    a: "Votre mot de passe est chiffré et vos notes de leçon ne sont visibles que par vous. Sur les avis et les questions, seuls votre prénom et l'initiale de votre nom apparaissent. Les paiements passent par Stripe : LearnHub ne voit jamais votre numéro de carte.",
  },
  {
    q: 'J’ai oublié mon mot de passe.',
    a: "Sur la page de connexion, choisissez « Mot de passe oublié ? » : vous recevrez par e-mail un lien valable une heure pour en choisir un nouveau.",
  },
];

/** Frequently asked questions, for the public home page. */
export function FaqSection() {
  const { t } = useTranslation();
  return (
    <Box component="section" aria-labelledby="faq-title" sx={{ maxWidth: 880, mx: 'auto', px: 2, py: { xs: 6, md: 8 } }} id="faq">
      <Typography variant="h2" id="faq-title" sx={{ mb: 1 }}>
        {t("Questions fréquentes")}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4, fontSize: '1.05rem' }}>
        {t("Tout ce qu'il faut savoir avant de commencer.")}
      </Typography>
      <Box data-testid="faq">
        {QUESTIONS.map((item, index) => (
          <Accordion
            key={t(item.q)}
            disableGutters
            elevation={0}
            sx={{ border: 1, borderColor: 'divider', '&:not(:last-of-type)': { borderBottom: 0 }, '&::before': { display: 'none' }, bgcolor: 'background.paper' }}
          >
            <AccordionSummary expandIcon={<ExpandMore />} aria-controls={`faq-${index}-content`} id={`faq-${index}-header`}>
              <Typography component="h3" sx={{ fontWeight: 600, fontSize: '1.02rem' }}>
                {t(item.q)}
              </Typography>
            </AccordionSummary>
            <AccordionDetails>
              <Typography color="text.secondary">{t(item.a)}</Typography>
            </AccordionDetails>
          </Accordion>
        ))}
      </Box>
    </Box>
  );
}
