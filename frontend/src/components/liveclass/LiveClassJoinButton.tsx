import VideocamOutlined from '@mui/icons-material/VideocamOutlined';
import { Button, Typography } from '@mui/material';
import { useTranslation } from 'react-i18next';
import { formatDateTime } from '../../lib/format';
import { useNow } from '../../lib/useNow';
import type { LiveClass } from '../../types/extras';

/**
 * Opens the meeting room in a new tab. For a learner the room opens 15 minutes before the start: until then the
 * button is disabled and says when it will open; the page asks the server again at that time to get the address.
 */
export function LiveClassJoinButton({
  liveClass,
  host = false,
  onOpen,
}: {
  liveClass: LiveClass;
  /** The trainer can open the room at any time, to prepare it */
  host?: boolean;
  /** Called once when the opening time is reached without an address: reload the list */
  onOpen?: () => void;
}) {
  const { t } = useTranslation();
  const now = useNow(20_000);
  const opensAt = new Date(liveClass.joinableAt).getTime();
  const reached = now >= opensAt;

  if (liveClass.joinUrl) {
    return (
      <Button
        variant="contained"
        size="small"
        startIcon={<VideocamOutlined />}
        href={liveClass.joinUrl}
        target="_blank"
        rel="noopener noreferrer"
        data-testid="live-class-join"
        aria-label={host ? `Ouvrir la salle : ${liveClass.title}` : t('Rejoindre : {{title}}', { title: liveClass.title })}
      >
        {host ? 'Ouvrir la salle' : t('Rejoindre')}
      </Button>
    );
  }
  if (reached && onOpen) {
    return (
      <Button variant="outlined" size="small" startIcon={<VideocamOutlined />} onClick={onOpen} data-testid="live-class-refresh">
        {t('Rejoindre')}
      </Button>
    );
  }
  return (
    <>
      <Button variant="outlined" size="small" startIcon={<VideocamOutlined />} disabled data-testid="live-class-join">
        {t('Rejoindre')}
      </Button>
      <Typography variant="body2" color="text.secondary">
        {t('Ouverture de la salle : {{date}}', { date: formatDateTime(liveClass.joinableAt) })}
      </Typography>
    </>
  );
}
