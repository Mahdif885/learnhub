import { Box, Typography } from '@mui/material';
import { useId, useRef, type KeyboardEvent } from 'react';

const MONO = '"JetBrains Mono", "Fira Code", Consolas, "Courier New", monospace';

/**
 * A plain code field: monospace, line numbers, Tab indents by two spaces. Escape then Tab leaves the field,
 * so the keyboard is never trapped.
 */
export function CodeEditor({
  value,
  onChange,
  label,
  minRows = 10,
  readOnly = false,
  testId,
}: {
  value: string;
  onChange?: (value: string) => void;
  label: string;
  minRows?: number;
  readOnly?: boolean;
  testId?: string;
}) {
  const id = useId();
  const escaped = useRef(false);
  const lines = Math.max(value.split('\n').length, minRows);

  const onKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === 'Escape') {
      escaped.current = true;
      return;
    }
    if (event.key === 'Tab' && !escaped.current && !readOnly && onChange) {
      event.preventDefault();
      const el = event.currentTarget;
      const { selectionStart: start, selectionEnd: end } = el;
      const next = value.slice(0, start) + '  ' + value.slice(end);
      onChange(next);
      requestAnimationFrame(() => el.setSelectionRange(start + 2, start + 2));
      return;
    }
    escaped.current = false;
  };

  return (
    <Box>
      <Typography component="label" htmlFor={id} variant="body2" sx={{ fontWeight: 600, display: 'block', mb: 0.5 }}>
        {label}
      </Typography>
      <Box
        sx={{
          display: 'flex',
          borderRadius: 1.5,
          overflow: 'hidden',
          bgcolor: '#14211D',
          color: '#E6EFEA',
          border: 1,
          borderColor: 'divider',
          '&:focus-within': { outline: (t) => `2px solid ${t.palette.primary.main}`, outlineOffset: 1 },
        }}
      >
        <Box
          aria-hidden
          sx={{ py: 1.5, px: 1, textAlign: 'right', color: '#7F958C', fontFamily: MONO, fontSize: '0.875rem', lineHeight: 1.6, userSelect: 'none', bgcolor: '#101A17' }}
        >
          {Array.from({ length: lines }, (_, i) => (
            <div key={i}>{i + 1}</div>
          ))}
        </Box>
        <Box
          component="textarea"
          id={id}
          value={value}
          readOnly={readOnly}
          onChange={(e: React.ChangeEvent<HTMLTextAreaElement>) => onChange?.(e.target.value)}
          onKeyDown={onKeyDown}
          spellCheck={false}
          autoCapitalize="off"
          autoComplete="off"
          rows={lines}
          aria-describedby={readOnly ? undefined : `${id}-help`}
          data-testid={testId}
          sx={{
            flex: 1,
            minWidth: 0,
            border: 0,
            outline: 0,
            resize: 'none',
            py: 1.5,
            px: 1.5,
            bgcolor: 'transparent',
            color: 'inherit',
            fontFamily: MONO,
            fontSize: '0.875rem',
            lineHeight: 1.6,
            whiteSpace: 'pre',
            overflowX: 'auto',
            overflowY: 'hidden',
            tabSize: 2,
          }}
        />
      </Box>
      {!readOnly && (
        <Typography id={`${id}-help`} variant="caption" color="text.secondary">
          Tab indente ; Échap puis Tab pour quitter le champ.
        </Typography>
      )}
    </Box>
  );
}
