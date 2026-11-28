import SearchIcon from '@mui/icons-material/Search';
import {
  Box,
  Button,
  InputAdornment,
  MenuItem,
  Pagination,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { catalogApi } from '../api/courses';
import { CourseCard } from '../components/course/CourseCard';
import { ErrorState, Loading } from '../components/QueryState';
import { LEVEL_LABELS, plural } from '../lib/format';
import type { CourseLevel } from '../types/course';

const PAGE_SIZE = 12;

/** Published courses. Filters live in the URL so a filtered catalog can be shared or bookmarked. */
export function CatalogPage() {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') ?? '';
  const category = params.get('category') ?? '';
  const level = params.get('level') ?? '';
  const price = params.get('price') ?? '';
  const sort = params.get('sort') ?? '';
  const page = Math.max(1, Number(params.get('page') ?? '1') || 1);

  const [search, setSearch] = useState(q);

  const update = (changes: Record<string, string>) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([key, value]) => (value ? next.set(key, value) : next.delete(key)));
    if (!('page' in changes)) next.delete('page');
    setParams(next, { replace: true });
  };

  // Search as you type, without one request per keystroke.
  useEffect(() => {
    if (search === q) return;
    const timer = setTimeout(() => {
      const next = new URLSearchParams(params);
      if (search) next.set('q', search);
      else next.delete('q');
      next.delete('page');
      setParams(next, { replace: true });
    }, 300);
    return () => clearTimeout(timer);
  }, [search, q, params, setParams]);

  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories, staleTime: 5 * 60_000 });
  const courses = useQuery({
    queryKey: ['catalog', q, category, level, price, sort, page],
    queryFn: () => catalogApi.search({ q, category, level, price, sort, page: page - 1, size: PAGE_SIZE }),
    placeholderData: keepPreviousData,
  });

  const filtered = Boolean(q || category || level || price);

  return (
    <Box sx={{ maxWidth: 1200 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Catalogue
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Choisissez une formation, découvrez son programme et inscrivez-vous en un clic.
      </Typography>

      <Box
        role="search"
        sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2, mb: 3 }}
      >
        <TextField
          label="Rechercher une formation"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          sx={{ gridColumn: '1 / -1' }}
          slotProps={{
            htmlInput: { 'data-testid': 'catalog-search' },
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <SearchIcon />
                </InputAdornment>
              ),
            },
          }}
        />
        <TextField select label="Catégorie" value={category} onChange={(event) => update({ category: event.target.value })}>
          <MenuItem value="">Toutes les catégories</MenuItem>
          {categories.data?.map((c) => (
            <MenuItem key={c.id} value={c.slug}>
              {c.name}
            </MenuItem>
          ))}
        </TextField>
        <TextField select label="Niveau" value={level} onChange={(event) => update({ level: event.target.value })}>
          <MenuItem value="">Tous les niveaux</MenuItem>
          {(Object.keys(LEVEL_LABELS) as CourseLevel[]).map((value) => (
            <MenuItem key={value} value={value}>
              {LEVEL_LABELS[value]}
            </MenuItem>
          ))}
        </TextField>
        <TextField select label="Prix" value={price} onChange={(event) => update({ price: event.target.value })} data-testid="catalog-price">
          <MenuItem value="">Tous les prix</MenuItem>
          <MenuItem value="free">Gratuits</MenuItem>
          <MenuItem value="paid">Payants</MenuItem>
        </TextField>
        <TextField select label="Trier par" value={sort} onChange={(event) => update({ sort: event.target.value })} data-testid="catalog-sort">
          <MenuItem value="">Les plus récents</MenuItem>
          <MenuItem value="popular">Les plus suivis</MenuItem>
          <MenuItem value="rating">Les mieux notés</MenuItem>
          <MenuItem value="price">Prix croissant</MenuItem>
        </TextField>
      </Box>

      {courses.isLoading && <Loading label="Chargement du catalogue" />}
      {courses.isError && <ErrorState error={courses.error} onRetry={() => courses.refetch()} />}

      {courses.data && (
        <>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }} aria-live="polite">
            {plural(courses.data.totalElements, 'formation')}
          </Typography>

          {courses.data.content.length === 0 ? (
            <Stack spacing={2} sx={{ alignItems: 'flex-start', py: 4 }}>
              <Typography variant="h4" component="p">
                {filtered ? 'Aucune formation ne correspond à ces critères.' : 'Aucune formation publiée pour le moment.'}
              </Typography>
              {filtered && (
                <Button
                  variant="outlined"
                  onClick={() => {
                    setSearch('');
                    setParams(new URLSearchParams(), { replace: true });
                  }}
                >
                  Effacer les filtres
                </Button>
              )}
            </Stack>
          ) : (
            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))',
                gap: 2.5,
                opacity: courses.isPlaceholderData ? 0.6 : 1,
              }}
            >
              {courses.data.content.map((course) => (
                <CourseCard key={course.id} course={course} />
              ))}
            </Box>
          )}

          {courses.data.totalPages > 1 && (
            <Pagination
              sx={{ mt: 4, display: 'flex', justifyContent: 'center' }}
              count={courses.data.totalPages}
              page={page}
              onChange={(_, value) => update({ page: String(value) })}
              color="primary"
            />
          )}
        </>
      )}
    </Box>
  );
}
