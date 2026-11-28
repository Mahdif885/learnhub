import { Box, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { relatedApi } from '../../api/notes';
import { CourseCard } from './CourseCard';

/** "Cours similaires": courses sharing skills or the category, at the bottom of a course page. */
export function RelatedCourses({ slug }: { slug: string }) {
  const related = useQuery({ queryKey: ['related', slug], queryFn: () => relatedApi.forCourse(slug), staleTime: 5 * 60_000 });
  if (!related.data || related.data.length === 0) return null;
  return (
    <Box component="section" aria-labelledby="related-title" sx={{ mt: 2, mb: 4 }} data-testid="related-courses">
      <Typography id="related-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
        Cours similaires
      </Typography>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(3, 1fr)' }, gap: 2.5, maxWidth: 1100 }}>
        {related.data.map((course) => (
          <CourseCard key={course.id} course={course} />
        ))}
      </Box>
    </Box>
  );
}
