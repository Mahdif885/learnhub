import { Box, Typography, useTheme } from '@mui/material';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import type { WeekCount } from '../../types/dashboard';

const weekLabel = (iso: string) =>
  new Date(`${iso}T00:00:00Z`).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', timeZone: 'UTC' });

/**
 * Counts per week, one series: thin bars rounded at the top, recessive grid, a tooltip on hover.
 * The title names the series, so there is no legend; the table below the chart gives the exact values.
 */
export function WeeklyBarChart({ title, unit, data, color }: { title: string; unit: string; data: WeekCount[]; color?: string }) {
  const theme = useTheme();
  const rows = data.map((d) => ({ week: weekLabel(d.weekStart), count: d.count }));
  const total = data.reduce((sum, d) => sum + d.count, 0);
  const summary = `${title} : ${total} sur ${data.length} semaines`;

  return (
    <Box component="figure" sx={{ m: 0 }}>
      <Typography component="figcaption" sx={{ fontWeight: 600, mb: 1 }}>
        {title}
      </Typography>
      <Box role="img" aria-label={summary} sx={{ height: 200 }}>
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={rows} margin={{ top: 8, right: 8, bottom: 0, left: -24 }} barCategoryGap="30%">
            <CartesianGrid vertical={false} stroke={theme.palette.divider} />
            <XAxis
              dataKey="week"
              tickLine={false}
              axisLine={{ stroke: theme.palette.divider }}
              tick={{ fill: theme.palette.text.secondary, fontSize: 12 }}
            />
            <YAxis
              allowDecimals={false}
              tickLine={false}
              axisLine={false}
              tick={{ fill: theme.palette.text.secondary, fontSize: 12 }}
            />
            <Tooltip
              cursor={{ fill: theme.palette.action.hover }}
              contentStyle={{
                background: theme.palette.background.paper,
                border: `1px solid ${theme.palette.divider}`,
                borderRadius: 8,
                color: theme.palette.text.primary,
              }}
              labelFormatter={(label) => `Semaine du ${label}`}
              formatter={(value) => [`${value} ${unit}`, '']}
              separator=""
            />
            <Bar dataKey="count" fill={color ?? theme.palette.primary.main} radius={[4, 4, 0, 0]} maxBarSize={28} />
          </BarChart>
        </ResponsiveContainer>
      </Box>
      <Box
        component="table"
        sx={{
          // Visually hidden, read by screen readers (MUI treats width: 1 as 100 %, hence the px units)
          position: 'absolute',
          width: '1px',
          height: '1px',
          margin: '-1px',
          padding: 0,
          border: 0,
          overflow: 'hidden',
          clip: 'rect(0 0 0 0)',
          whiteSpace: 'nowrap',
        }}
      >
        <caption>{title}</caption>
        <thead>
          <tr>
            <th>Semaine</th>
            <th>{unit}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.week}>
              <td>{r.week}</td>
              <td>{r.count}</td>
            </tr>
          ))}
        </tbody>
      </Box>
    </Box>
  );
}
