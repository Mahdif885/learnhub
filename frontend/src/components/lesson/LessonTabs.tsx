import { useTranslation } from 'react-i18next';
import { Box, Tab, Tabs } from '@mui/material';
import { useState } from 'react';
import { useLocation } from 'react-router-dom';
import { LessonQuestions } from '../qa/LessonQuestions';
import { LessonNotes } from './LessonNotes';
import { LessonStudyAid } from './LessonStudyAid';

type TabKey = 'qa' | 'notes' | 'review';

/** Under a lesson: the questions and answers, the learner's own notes, and AI revision cards. */
export function LessonTabs({ lessonId, courseId, slug, video }: { lessonId: number; courseId: number; slug: string; video: boolean }) {
  const { t } = useTranslation();
  const location = useLocation();
  // A link to a question (#question-12) always opens the questions; #notes opens the notes
  const [tab, setTab] = useState<TabKey>(() => (location.hash === '#notes' ? 'notes' : location.hash === '#revision' ? 'review' : 'qa'));
  return (
    <Box sx={{ mt: 5 }}>
      <Tabs
        value={tab}
        onChange={(_, value: TabKey) => setTab(value)}
        variant="scrollable"
        allowScrollButtonsMobile
        sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}>
        <Tab value="qa" label={t("Questions et réponses")} id="tab-qa" aria-controls="panel-qa" data-testid="tab-qa" />
        <Tab value="notes" label={t("Mes notes")} id="tab-notes" aria-controls="panel-notes" data-testid="tab-notes" />
        <Tab value="review" label={t("Révision")} id="tab-review" aria-controls="panel-review" data-testid="tab-review" />
      </Tabs>
      <Box role="tabpanel" id="panel-qa" aria-labelledby="tab-qa" hidden={tab !== 'qa'}>
        {tab === 'qa' && <LessonQuestions lessonId={lessonId} embedded />}
      </Box>
      <Box role="tabpanel" id="panel-notes" aria-labelledby="tab-notes" hidden={tab !== 'notes'}>
        {tab === 'notes' && <LessonNotes lessonId={lessonId} courseId={courseId} slug={slug} video={video} />}
      </Box>
      <Box role="tabpanel" id="panel-review" aria-labelledby="tab-review" hidden={tab !== 'review'}>
        {tab === 'review' && <LessonStudyAid lessonId={lessonId} />}
      </Box>
    </Box>
  );
}
