import { Box } from '@mui/material';
import type { ReactNode } from 'react';
import { mediaUrl } from '../../api/client';
import { tokens } from '../../theme/theme';

type Size = number | string;
/** Fixed height, or per breakpoint: { xs: 120, sm: '100%' }. */
type Height = Size | Partial<Record<'xs' | 'sm' | 'md' | 'lg', Size>>;

interface Palette {
  from: string;
  to: string;
  /** Shapes drawn over the background */
  ink: string;
  soft: string;
}

/** One palette per category; other categories use the generic one, varied by course id. */
const PALETTES: Record<string, Palette> = {
  'developpement-web': { from: '#17322B', to: '#1E6B52', ink: '#F4F7F6', soft: '#5FBF98' },
  'data-ia': { from: '#1D2F55', to: '#2F5BB7', ink: '#F4F7F6', soft: '#8DB4FF' },
  design: { from: '#4A2A55', to: '#8A4F8F', ink: '#FFF6FB', soft: '#E7A8D6' },
  'devops-cloud': { from: '#173F45', to: '#2E7C80', ink: '#F2FBFB', soft: '#7FD4D0' },
};
const GENERIC: Palette[] = [
  { from: '#3E2C1C', to: '#8A5A2B', ink: '#FFF8EE', soft: '#F2C66D' },
  { from: '#2B2F45', to: '#55608F', ink: '#F5F6FF', soft: '#AEB8F2' },
  { from: '#2D3A26', to: '#5E7A3E', ink: '#F7FBEF', soft: '#C2DE8E' },
];

/** Small deterministic variations so two courses of a category do not look identical. */
const jitter = (id: number, i: number, range: number) => (((id * 37 + i * 101) % 97) / 97 - 0.5) * range;

function WebMotif({ p, id }: { p: Palette; id: number }) {
  const lines = [120, 90, 150, 70, 110];
  return (
    <g>
      <g transform={`translate(${212 + jitter(id, 1, 16)} ${42 + jitter(id, 2, 10)}) rotate(-4)`}>
        <rect width="168" height="128" rx="10" fill={p.ink} opacity="0.12" />
        <rect width="168" height="22" rx="10" fill={p.ink} opacity="0.18" />
        {[14, 28, 42].map((x) => (
          <circle key={x} cx={x} cy="11" r="4" fill={p.ink} opacity="0.55" />
        ))}
        {lines.map((w, i) => (
          <rect key={i} x={i % 2 ? 30 : 16} y={38 + i * 16} width={w * 0.8} height="7" rx="3.5" fill={i === 2 ? p.soft : p.ink} opacity={i === 2 ? 0.9 : 0.35} />
        ))}
      </g>
      <text x={56 + jitter(id, 3, 20)} y="150" fontFamily="ui-monospace, monospace" fontSize="64" fontWeight="700" fill={p.soft} opacity="0.85">
        {'</>'}
      </text>
    </g>
  );
}

function DataMotif({ p, id }: { p: Palette; id: number }) {
  const bars = [46, 78, 62, 104, 88, 126].map((h, i) => h + jitter(id, i, 26));
  const nodes = [
    [70, 60],
    [120, 40],
    [150, 90],
    [96, 112],
    [44, 120],
  ];
  return (
    <g>
      <g transform="translate(220 190)">
        {bars.map((h, i) => (
          <rect key={i} x={i * 26} y={-h} width="17" height={h} rx="4" fill={i === bars.length - 1 ? p.soft : p.ink} opacity={i === bars.length - 1 ? 0.95 : 0.3} />
        ))}
        <rect x="-6" y="0" width="160" height="2" fill={p.ink} opacity="0.4" />
      </g>
      <g opacity="0.85">
        {nodes.map(([x, y], i) =>
          nodes.slice(i + 1).map(([x2, y2], j) =>
            (i + j) % 2 === 0 ? <line key={`${i}-${j}`} x1={x} y1={y} x2={x2} y2={y2} stroke={p.ink} strokeOpacity="0.35" strokeWidth="2" /> : null,
          ),
        )}
        {nodes.map(([x, y], i) => (
          <circle key={i} cx={x} cy={y} r={i === 2 ? 9 : 6} fill={i === 2 ? p.soft : p.ink} opacity={i === 2 ? 1 : 0.7} />
        ))}
      </g>
    </g>
  );
}

function DesignMotif({ p, id }: { p: Palette; id: number }) {
  return (
    <g>
      <circle cx={250 + jitter(id, 1, 20)} cy="96" r="58" fill={p.soft} opacity="0.75" />
      <circle cx={300 + jitter(id, 2, 20)} cy="128" r="58" fill={p.ink} opacity="0.18" />
      <rect x="90" y="58" width="92" height="92" rx="18" fill={p.ink} opacity="0.14" transform={`rotate(${12 + jitter(id, 3, 10)} 136 104)`} />
      <path d="M40 176 C 110 120, 160 210, 240 160 S 360 120, 380 170" fill="none" stroke={p.ink} strokeOpacity="0.55" strokeWidth="4" strokeLinecap="round" />
      <circle cx="240" cy="160" r="7" fill={p.ink} />
      <rect x="232" y="152" width="16" height="16" fill="none" stroke={p.ink} strokeWidth="2" opacity="0.7" />
    </g>
  );
}

function DevopsMotif({ p, id }: { p: Palette; id: number }) {
  const box = (x: number, y: number, key: string, accent = false) => (
    <g key={key} transform={`translate(${x} ${y})`}>
      <rect width="62" height="34" rx="5" fill={accent ? p.soft : p.ink} opacity={accent ? 0.95 : 0.22} />
      {[12, 26, 40].map((lx) => (
        <rect key={lx} x={lx} y="8" width="5" height="18" rx="2" fill={accent ? p.from : p.ink} opacity={accent ? 0.5 : 0.35} />
      ))}
    </g>
  );
  const sx = 190 + jitter(id, 1, 10);
  return (
    <g>
      <path
        d="M72 112 a30 30 0 0 1 28 -40 a40 40 0 0 1 74 10 a26 26 0 0 1 6 52 h-98 a24 24 0 0 1 -10 -22 z"
        fill={p.ink}
        opacity="0.16"
      />
      {box(sx, 140, 'a')}
      {box(sx + 68, 140, 'b', true)}
      {box(sx + 136, 140, 'c')}
      {box(sx + 34, 102, 'd')}
      {box(sx + 102, 102, 'e')}
      {box(sx + 68, 64, 'f')}
    </g>
  );
}

function GitMotif({ p, id }: { p: Palette; id: number }) {
  const y1 = 78 + jitter(id, 1, 8);
  const y2 = 148;
  const main = [60, 120, 180, 250, 320];
  return (
    <g strokeLinecap="round">
      <line x1="40" y1={y1} x2="350" y2={y1} stroke={p.ink} strokeOpacity="0.45" strokeWidth="5" />
      <path d={`M120 ${y1} C 150 ${y1}, 150 ${y2}, 180 ${y2} L 250 ${y2} C 280 ${y2}, 280 ${y1}, 320 ${y1}`} fill="none" stroke={p.soft} strokeWidth="5" />
      {main.map((x, i) => (
        <circle key={x} cx={x} cy={y1} r={i === 4 ? 13 : 10} fill={i === 4 ? p.soft : p.from} stroke={p.ink} strokeWidth="4" />
      ))}
      {[180, 215, 250].map((x) => (
        <circle key={x} cx={x} cy={y2} r="9" fill={p.from} stroke={p.soft} strokeWidth="4" />
      ))}
    </g>
  );
}

function NeuralMotif({ p, id }: { p: Palette; id: number }) {
  const layers = [3, 5, 4, 2];
  const pos = layers.map((n, l) =>
    Array.from({ length: n }, (_, i) => [110 + l * 70, 112 + (i - (n - 1) / 2) * 30 + jitter(id, l * 7 + i, 6)] as const),
  );
  return (
    <g>
      {pos.slice(0, -1).map((layer, l) =>
        layer.map(([x, y], i) =>
          pos[l + 1]!.map(([x2, y2], j) => (
            <line key={`${l}-${i}-${j}`} x1={x} y1={y} x2={x2} y2={y2} stroke={p.ink} strokeOpacity={(i + j) % 3 === 0 ? 0.5 : 0.18} strokeWidth="1.6" />
          )),
        ),
      )}
      {pos.map((layer, l) =>
        layer.map(([x, y], i) => (
          <circle key={`${l}-${i}`} cx={x} cy={y} r="8.5" fill={l === layers.length - 1 && i === 0 ? p.soft : p.from} stroke={p.ink} strokeOpacity="0.8" strokeWidth="2.5" />
        )),
      )}
    </g>
  );
}

function DatabaseMotif({ p, id }: { p: Palette; id: number }) {
  const cx = 110 + jitter(id, 1, 10);
  return (
    <g>
      {[0, 1, 2].map((i) => (
        <g key={i}>
          <path d={`M${cx - 52} ${70 + i * 36} v26 a52 14 0 0 0 104 0 v-26`} fill={p.ink} opacity={0.14 + i * 0.05} />
          <ellipse cx={cx} cy={70 + i * 36} rx="52" ry="14" fill={i === 0 ? p.soft : p.ink} opacity={i === 0 ? 0.9 : 0.25} />
        </g>
      ))}
      <g transform="translate(212 58)">
        {[0, 1, 2, 3, 4].map((r) =>
          [0, 1, 2].map((c) => (
            <rect key={`${r}-${c}`} x={c * 52} y={r * 24} width="48" height="20" rx="3" fill={r === 0 ? p.soft : p.ink} opacity={r === 0 ? 0.85 : r === 2 && c === 1 ? 0.5 : 0.18} />
          )),
        )}
      </g>
    </g>
  );
}

function GenericMotif({ p, id }: { p: Palette; id: number }) {
  return (
    <g>
      {[0, 1, 2, 3].map((i) => (
        <rect key={i} x={210 + i * 40} y={170 - i * 34} width="40" height={34 + i * 34} fill={i === 3 ? p.soft : p.ink} opacity={i === 3 ? 0.9 : 0.14 + i * 0.06} />
      ))}
      <circle cx={90 + jitter(id, 1, 30)} cy="90" r="46" fill={p.ink} opacity="0.12" />
    </g>
  );
}

type Motif = (props: { p: Palette; id: number }) => ReactNode;

/** Subject of the course, from its title, for a more specific illustration than the category. */
const SUBJECTS: [RegExp, Motif][] = [
  [/\bgit/i, GitMotif],
  [/intelligence artificielle|\bia\b|machine learning|r[ée]seaux? de neurones/i, NeuralMotif],
  [/\bsql\b|base de donn[ée]es|postgres|mysql/i, DatabaseMotif],
  [/docker|kubernetes|conteneur/i, DevopsMotif],
  [/python|pandas|analyse de donn[ée]es|statistique/i, DataMotif],
  [/react|javascript|html|css|web/i, WebMotif],
];

const MOTIFS: Record<string, Motif> = {
  'developpement-web': WebMotif,
  'data-ia': DataMotif,
  design: DesignMotif,
  'devops-cloud': DevopsMotif,
};

/**
 * Course image. Without an uploaded thumbnail, draws an illustrated cover: an illustration of the course's
 * subject when the title names one (Git, AI, SQL, Docker…), otherwise of its category, in the category's colors.
 */
export function CourseCover({
  id,
  title,
  thumbnailUrl,
  category,
  height = 150,
  radius = 0,
}: {
  id: number;
  title: string;
  thumbnailUrl: string | null;
  /** Category slug, which picks the illustration */
  category?: string | null;
  height?: Height;
  radius?: number;
}) {
  if (thumbnailUrl) {
    return (
      <Box
        component="img"
        src={mediaUrl(thumbnailUrl)}
        alt=""
        loading="lazy"
        sx={{ display: 'block', width: '100%', height, objectFit: 'cover', borderRadius: `${radius}px` }}
      />
    );
  }
  const p = (category && PALETTES[category]) || GENERIC[id % GENERIC.length]!;
  const Illustration: Motif =
    SUBJECTS.find(([pattern]) => pattern.test(title))?.[1] ?? (category ? MOTIFS[category] : undefined) ?? GenericMotif;
  const gradient = `cover-${id}`;
  return (
    <Box aria-hidden data-title={title} sx={{ height, borderRadius: `${radius}px`, overflow: 'hidden', bgcolor: p.from }}>
      <svg viewBox="0 0 400 225" preserveAspectRatio="xMidYMid slice" width="100%" height="100%" style={{ display: 'block' }}>
        <defs>
          <linearGradient id={gradient} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor={p.from} />
            <stop offset="1" stopColor={p.to} />
          </linearGradient>
        </defs>
        <rect width="400" height="225" fill={`url(#${gradient})`} />
        <circle cx={360 + jitter(id, 7, 30)} cy="-10" r="90" fill={p.ink} opacity="0.06" />
        <circle cx="20" cy="230" r="70" fill={p.ink} opacity="0.05" />
        <Illustration p={p} id={id} />
        <circle cx="366" cy="44" r="7" fill={tokens.saffron} />
      </svg>
    </Box>
  );
}
