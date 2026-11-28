import { Box, Tab, Tabs } from '@mui/material';
import { useState } from 'react';
import { useLocation } from 'react-router-dom';
import { LessonQuestions } from '../qa/LessonQuestions';
import { LessonNotes } from './LessonNotes';

type TabKey = 'qa' | 'notes';

/** Under a lesson: the questions and answers, and the learner's own notes. */
export function LessonTabs({ lessonId, courseId, slug, video }: { lessonId: number; courseId: number; slug: string; video: boolean }) {
  const location = useLocation();
  // A link to a question (#question-12) always opens the questions; #notes opens the notes
  const [tab, setTab] = useState<TabKey>(() => (location.hash === '#notes' ? 'notes' : 'qa'));
  return (
    <Box sx={{ mt: 5 }}>
      <Tabs value={tab} onChange={(_, value: TabKey) => setTab(value)} sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}>
        <Tab value="qa" label="Questions et réponses" id="tab-qa" aria-controls="panel-qa" data-testid="tab-qa" />
        <Tab value="notes" label="Mes notes" id="tab-notes" aria-controls="panel-notes" data-testid="tab-notes" />
      </Tabs>
      <Box role="tabpanel" id="panel-qa" aria-labelledby="tab-qa" hidden={tab !== 'qa'}>
        {tab === 'qa' && <LessonQuestions lessonId={lessonId} embedded />}
      </Box>
      <Box role="tabpanel" id="panel-notes" aria-labelledby="tab-notes" hidden={tab !== 'notes'}>
        {tab === 'notes' && <LessonNotes lessonId={lessonId} courseId={courseId} slug={slug} video={video} />}
      </Box>
    </Box>
  );
}
