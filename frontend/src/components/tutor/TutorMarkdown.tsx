import { Box } from '@mui/material';
import Markdown from 'react-markdown';

/**
 * Renders a tutor answer written in Markdown (paragraphs, lists, bold, code).
 * Raw HTML in the answer is not rendered: react-markdown escapes it by default.
 */
export function TutorMarkdown({ text }: { text: string }) {
  return (
    <Box
      sx={{
        overflowWrap: 'anywhere',
        '& > :first-of-type': { mt: 0 },
        '& > :last-child': { mb: 0 },
        '& p': { my: 1 },
        '& ul, & ol': { my: 1, pl: 2.5 },
        '& li': { my: 0.25 },
        '& h1, & h2, & h3, & h4': { fontSize: '1rem', fontWeight: 700, mt: 1.5, mb: 0.5 },
        '& code': {
          fontFamily: 'ui-monospace, "Cascadia Code", Consolas, monospace',
          fontSize: '0.88em',
          bgcolor: 'action.hover',
          px: 0.5,
          borderRadius: '4px',
        },
        '& pre': { bgcolor: 'action.hover', p: 1.5, borderRadius: '8px', overflowX: 'auto', my: 1 },
        '& pre code': { bgcolor: 'transparent', p: 0 },
        '& blockquote': { borderLeft: 3, borderColor: 'divider', m: 0, pl: 1.5, color: 'text.secondary' },
      }}
    >
      <Markdown
        components={{
          a: ({ href, children }) => (
            <a href={href} target="_blank" rel="noopener noreferrer">
              {children}
            </a>
          ),
        }}
      >
        {text}
      </Markdown>
    </Box>
  );
}
