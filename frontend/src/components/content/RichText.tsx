import Check from '@mui/icons-material/Check';
import ContentCopy from '@mui/icons-material/ContentCopy';
import { Box, IconButton, Tooltip, type SxProps, type Theme } from '@mui/material';
import { isValidElement, useState, type ReactNode } from 'react';
import Markdown from 'react-markdown';
import rehypeHighlight from 'rehype-highlight';
import remarkBreaks from 'remark-breaks';
import remarkGfm from 'remark-gfm';

/** Plain text of a rendered code block, for the copy button. */
function textOf(node: ReactNode): string {
  if (typeof node === 'string' || typeof node === 'number') return String(node);
  if (Array.isArray(node)) return node.map(textOf).join('');
  if (isValidElement<{ children?: ReactNode }>(node)) return textOf(node.props.children);
  return '';
}

function CodeBlock({ children }: { children?: ReactNode }) {
  const [copied, setCopied] = useState(false);
  const code = textOf(children).replace(/\n$/, '');
  const language = isValidElement<{ className?: string }>(children)
    ? /language-(\w+)/.exec(children.props.className ?? '')?.[1]
    : undefined;
  return (
    <Box sx={{ position: 'relative', my: 2 }} className="code-block">
      {language && (
        <Box
          component="span"
          aria-hidden
          sx={{ position: 'absolute', top: 8, left: 14, fontSize: '0.72rem', textTransform: 'uppercase', letterSpacing: '0.06em', color: 'text.secondary' }}
        >
          {language}
        </Box>
      )}
      <Tooltip title={copied ? 'Copié' : 'Copier le code'}>
        <IconButton
          size="small"
          aria-label="Copier le code"
          onClick={() => {
            void navigator.clipboard?.writeText(code).then(() => {
              setCopied(true);
              setTimeout(() => setCopied(false), 1500);
            });
          }}
          sx={{ position: 'absolute', top: 4, right: 4 }}
        >
          {copied ? <Check fontSize="small" /> : <ContentCopy fontSize="small" />}
        </IconButton>
      </Tooltip>
      <pre style={{ paddingTop: language ? 30 : undefined }}>{children}</pre>
    </Box>
  );
}

const codeColors = (theme: Theme) => ({
  '& .hljs-keyword, & .hljs-selector-tag, & .hljs-built_in, & .hljs-meta .hljs-keyword': { color: '#A3336B' },
  '& .hljs-string, & .hljs-attr, & .hljs-template-tag, & .hljs-regexp': { color: '#1E6B52' },
  '& .hljs-number, & .hljs-literal, & .hljs-symbol': { color: '#9A5B00' },
  '& .hljs-comment, & .hljs-quote': { color: '#6A7772', fontStyle: 'italic' },
  '& .hljs-title, & .hljs-title.function_, & .hljs-section': { color: '#2F5BB7' },
  '& .hljs-tag, & .hljs-name, & .hljs-attribute, & .hljs-variable, & .hljs-type': { color: '#7A3FB0' },
  ...theme.applyStyles('dark', {
    '& .hljs-keyword, & .hljs-selector-tag, & .hljs-built_in, & .hljs-meta .hljs-keyword': { color: '#F28FBC' },
    '& .hljs-string, & .hljs-attr, & .hljs-template-tag, & .hljs-regexp': { color: '#7FD4A8' },
    '& .hljs-number, & .hljs-literal, & .hljs-symbol': { color: '#F2C66D' },
    '& .hljs-comment, & .hljs-quote': { color: '#93A39C', fontStyle: 'italic' },
    '& .hljs-title, & .hljs-title.function_, & .hljs-section': { color: '#8DB4FF' },
    '& .hljs-tag, & .hljs-name, & .hljs-attribute, & .hljs-variable, & .hljs-type': { color: '#C9A4F2' },
  }),
});

/**
 * Formatted text written in Markdown: lessons and AI tutor answers.
 * Headings, lists, tables, quotes, links and highlighted code blocks; single line breaks are kept,
 * so lessons written as plain text keep their layout. Raw HTML is never rendered.
 */
export function RichText({ text, variant = 'lesson', sx }: { text: string; variant?: 'lesson' | 'chat'; sx?: SxProps<Theme> }) {
  const lesson = variant === 'lesson';
  return (
    <Box
      sx={[
        (theme) => ({
          overflowWrap: 'anywhere',
          fontSize: lesson ? '1.05rem' : undefined,
          lineHeight: lesson ? 1.75 : 1.6,
          '& > :first-of-type': { mt: 0 },
          '& > :last-child': { mb: 0 },
          '& p': { my: lesson ? 1.75 : 1 },
          '& h1, & h2, & h3, & h4': {
            fontFamily: '"Bricolage Grotesque", "Segoe UI", sans-serif',
            fontWeight: 600,
            lineHeight: 1.3,
            mt: lesson ? 4 : 1.5,
            mb: lesson ? 1.5 : 0.5,
          },
          '& h1, & h2': { fontSize: lesson ? '1.55rem' : '1.05rem' },
          '& h3': { fontSize: lesson ? '1.3rem' : '1rem' },
          '& h4': { fontSize: lesson ? '1.1rem' : '1rem' },
          '& ul, & ol': { my: lesson ? 1.75 : 1, pl: 3 },
          '& li': { my: 0.5 },
          '& li::marker': { color: 'primary.main' },
          '& a': { color: 'primary.main' },
          '& strong': { fontWeight: 700 },
          '& :not(pre) > code': {
            fontFamily: 'ui-monospace, "Cascadia Code", Consolas, monospace',
            fontSize: '0.88em',
            bgcolor: 'action.hover',
            px: 0.6,
            py: 0.15,
            borderRadius: '5px',
          },
          '& pre': {
            m: 0,
            fontFamily: 'ui-monospace, "Cascadia Code", Consolas, monospace',
            fontSize: lesson ? '0.92rem' : '0.85rem',
            lineHeight: 1.6,
            bgcolor: 'background.paper',
            border: 1,
            borderColor: 'divider',
            p: 2,
            pr: 6,
            borderRadius: '10px',
            overflowX: 'auto',
          },
          '& blockquote': {
            m: 0,
            my: 2,
            px: 2,
            py: 1.5,
            borderLeft: 4,
            borderColor: 'secondary.main',
            bgcolor: 'action.hover',
            borderRadius: '0 10px 10px 0',
            '& p': { my: 0.5 },
          },
          '& table': { borderCollapse: 'collapse', my: 2, width: '100%', fontSize: '0.95rem', display: 'block', overflowX: 'auto' },
          '& th, & td': { border: 1, borderColor: 'divider', px: 1.5, py: 1, textAlign: 'left' },
          '& th': { bgcolor: 'action.hover', fontWeight: 600 },
          '& hr': { border: 0, borderTop: 1, borderColor: 'divider', my: 3 },
          ...codeColors(theme),
        }),
        ...(Array.isArray(sx) ? sx : [sx]),
      ]}
    >
      <Markdown
        remarkPlugins={[remarkGfm, remarkBreaks]}
        rehypePlugins={[[rehypeHighlight, { detect: false, ignoreMissing: true }]]}
        components={{
          pre: ({ children }) => <CodeBlock>{children}</CodeBlock>,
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
