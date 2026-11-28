import CheckCircle from '@mui/icons-material/CheckCircle';
import ErrorOutlineOutlined from '@mui/icons-material/ErrorOutlineOutlined';
import { Alert, Box, Stack, Typography } from '@mui/material';
import type { RunResult } from '../../lib/codeRunner';

/** The outcome of a test run: one line per test, the error of the failing ones, console output. */
export function TestResults({ result }: { result: RunResult }) {
  const passedCount = result.tests.filter((t) => t.passed).length;
  return (
    <Box role="status" data-testid="test-results">
      {result.error ? (
        <Alert severity="error" sx={{ fontFamily: 'monospace', whiteSpace: 'pre-wrap' }}>
          {result.error}
        </Alert>
      ) : (
        <>
          <Typography sx={{ fontWeight: 700, mb: 1, color: result.passed ? 'success.main' : 'text.primary' }}>
            {result.passed ? `Tous les tests passent (${passedCount}/${result.tests.length}).` : `${passedCount} test(s) sur ${result.tests.length} passent.`}
          </Typography>
          <Stack component="ul" spacing={0.75} sx={{ listStyle: 'none', p: 0, m: 0 }}>
            {result.tests.map((t) => (
              <Stack component="li" key={t.name} direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
                {t.passed ? (
                  <CheckCircle color="success" fontSize="small" sx={{ mt: 0.25 }} aria-label="réussi" />
                ) : (
                  <ErrorOutlineOutlined color="error" fontSize="small" sx={{ mt: 0.25 }} aria-label="échoué" />
                )}
                <Box sx={{ minWidth: 0 }}>
                  <Typography>{t.name}</Typography>
                  {t.error && (
                    <Typography variant="body2" color="error" sx={{ fontFamily: 'monospace', overflowWrap: 'anywhere' }}>
                      {t.error}
                    </Typography>
                  )}
                </Box>
              </Stack>
            ))}
          </Stack>
        </>
      )}
      {result.logs.length > 0 && (
        <Box sx={{ mt: 1.5 }}>
          <Typography variant="body2" sx={{ fontWeight: 600 }}>
            Console
          </Typography>
          <Box
            component="pre"
            sx={{ m: 0, mt: 0.5, p: 1.25, borderRadius: 1, bgcolor: 'action.hover', fontSize: '0.8rem', overflowX: 'auto', maxHeight: 160 }}
          >
            {result.logs.join('\n')}
          </Box>
        </Box>
      )}
    </Box>
  );
}
