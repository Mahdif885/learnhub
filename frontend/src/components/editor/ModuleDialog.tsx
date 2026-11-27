import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField } from '@mui/material';
import { useState } from 'react';
import { parseApiError } from '../../api/client';

/** Create or rename a module. */
export function ModuleDialog({
  open,
  initial,
  onSave,
  onClose,
}: {
  open: boolean;
  initial?: { title: string; description: string | null };
  onSave: (title: string, description: string | null) => Promise<unknown>;
  onClose: () => void;
}) {
  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      {/* Remounted on each opening so the fields start from `initial`. */}
      {open && <ModuleForm initial={initial} onSave={onSave} onClose={onClose} />}
    </Dialog>
  );
}

function ModuleForm({
  initial,
  onSave,
  onClose,
}: {
  initial?: { title: string; description: string | null };
  onSave: (title: string, description: string | null) => Promise<unknown>;
  onClose: () => void;
}) {
  const [title, setTitle] = useState(initial?.title ?? '');
  const [description, setDescription] = useState(initial?.description ?? '');
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const titleError = touched && !title.trim() ? 'Donnez un titre au module' : undefined;

  const submit = async () => {
    setTouched(true);
    if (!title.trim()) return;
    setSaving(true);
    setError(null);
    try {
      await onSave(title.trim(), description.trim() || null);
      onClose();
    } catch (e) {
      setError(parseApiError(e).message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        void submit();
      }}
    >
      <DialogTitle>{initial ? 'Modifier le module' : 'Nouveau module'}</DialogTitle>
      <DialogContent>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            label="Titre du module"
            autoFocus
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            onBlur={() => setTouched(true)}
            error={Boolean(titleError)}
            helperText={titleError ?? 'Par exemple : Les fondamentaux'}
            slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'module-title' } }}
          />
          <TextField
            label="Description (facultatif)"
            multiline
            minRows={2}
            value={description}
            onChange={(event) => setDescription(event.target.value)}
            slotProps={{ htmlInput: { maxLength: 1000 } }}
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Annuler</Button>
        <Button type="submit" variant="contained" disabled={saving} data-testid="module-save">
          {initial ? 'Enregistrer' : 'Ajouter le module'}
        </Button>
      </DialogActions>
    </form>
  );
}
