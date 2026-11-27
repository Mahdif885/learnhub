import ChatBubbleOutline from '@mui/icons-material/ChatBubbleOutlineOutlined';
import { Box, Button, Chip, Paper, Stack, Tab, Tabs, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink, useSearchParams } from 'react-router-dom';
import { qaApi } from '../api/qa';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDateTime, formatRelative, plural } from '../lib/format';

/**
 * The trainer's questions inbox: questions asked under the lessons of their courses (all courses for an admin).
 * It refreshes when a QUESTION_ASKED notification arrives.
 */
export function QuestionsInboxPage() {
  const [params, setParams] = useSearchParams();
  const all = params.get('filter') === 'all';
  const inbox = useQuery({ queryKey: ['questions-inbox', all], queryFn: () => qaApi.inbox(!all) });

  return (
    <Box sx={{ maxWidth: 960 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Questions des apprenants
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 2 }}>
        Les questions posées sous les leçons de vos cours. Votre réponse est mise en avant et l'apprenant est prévenu.
      </Typography>
      <Tabs
        value={all ? 'all' : 'open'}
        onChange={(_, value) => setParams(value === 'all' ? { filter: 'all' } : {}, { replace: true })}
        sx={{ mb: 2.5, borderBottom: 1, borderColor: 'divider' }}
      >
        <Tab value="open" label="À répondre" />
        <Tab value="all" label="Toutes" />
      </Tabs>

      {inbox.isLoading && <Loading />}
      {inbox.isError && <ErrorState error={inbox.error} onRetry={() => inbox.refetch()} />}
      {inbox.data && inbox.data.length === 0 && (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <ChatBubbleOutline sx={{ color: 'text.secondary', mb: 1 }} />
          <Typography sx={{ fontWeight: 600 }}>{all ? 'Aucune question pour le moment.' : 'Tout est répondu.'}</Typography>
          <Typography color="text.secondary">Les nouvelles questions apparaissent ici et dans vos notifications.</Typography>
        </Paper>
      )}
      <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="inbox">
        {inbox.data?.map((item) => (
          <Paper component="li" variant="outlined" key={item.questionId} sx={{ p: { xs: 2, sm: 2.5 } }} data-testid="inbox-item">
            <Typography variant="body2" color="text.secondary" sx={{ mb: 0.5 }}>
              {item.courseTitle} · {item.lessonTitle}
            </Typography>
            <Typography component="h2" sx={{ fontWeight: 600, fontSize: '1.05rem', overflowWrap: 'anywhere' }}>
              {item.title}
            </Typography>
            <Typography
              color="text.secondary"
              sx={{ mt: 0.5, display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden', overflowWrap: 'anywhere' }}
            >
              {item.body}
            </Typography>
            <Stack direction="row" spacing={1.5} useFlexGap sx={{ mt: 1.5, alignItems: 'center', flexWrap: 'wrap' }}>
              <Typography variant="body2">
                <strong>{item.authorName}</strong>{' '}
                <Box component="span" sx={{ color: 'text.secondary' }} title={formatDateTime(item.createdAt)}>
                  {formatRelative(item.createdAt)}
                </Box>
              </Typography>
              <Typography variant="body2" color="text.secondary">
                {plural(item.answerCount, 'réponse')}
              </Typography>
              {item.answered ? <Chip size="small" label="Répondu" variant="outlined" /> : <Chip size="small" color="secondary" label="À répondre" />}
              <Box sx={{ flex: 1 }} />
              <Button
                variant={item.answered ? 'outlined' : 'contained'}
                size="small"
                component={RouterLink}
                to={`/learn/${item.courseSlug}/${item.lessonId}#question-${item.questionId}`}
              >
                {item.answered ? 'Voir la discussion' : 'Répondre'}
              </Button>
            </Stack>
          </Paper>
        ))}
      </Stack>
    </Box>
  );
}
