import { Chip } from '@mui/material';
import { LEVEL_LABELS, STATUS_LABELS } from '../../lib/format';
import type { CourseLevel, CourseStatus } from '../../types/course';

export function LevelChip({ level }: { level: CourseLevel }) {
  return <Chip size="small" variant="outlined" label={LEVEL_LABELS[level]} />;
}

export function StatusChip({ status }: { status: CourseStatus }) {
  return (
    <Chip
      size="small"
      data-testid="course-status"
      label={STATUS_LABELS[status]}
      color={status === 'PUBLISHED' ? 'success' : 'default'}
      variant={status === 'PUBLISHED' ? 'filled' : 'outlined'}
    />
  );
}
