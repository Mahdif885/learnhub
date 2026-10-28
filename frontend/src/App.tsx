import { Route, Routes } from 'react-router-dom';
import { RedirectIfAuthenticated, RequireAuth } from './auth/RequireAuth';
import { AppLayout } from './layouts/AppLayout';
import { AuthLayout } from './layouts/AuthLayout';
import { AdminPage } from './pages/AdminPage';
import { CatalogPage } from './pages/CatalogPage';
import { CourseDetailPage } from './pages/CourseDetailPage';
import { CourseEditorPage } from './pages/CourseEditorPage';
import { DashboardPage } from './pages/DashboardPage';
import { ForbiddenPage, NotFoundPage } from './pages/ErrorPages';
import { LessonPage } from './pages/LessonPage';
import { LoginPage } from './pages/LoginPage';
import { MyCoursesPage } from './pages/MyCoursesPage';
import { RegisterPage } from './pages/RegisterPage';
import { StudioPage } from './pages/StudioPage';

/**
 * Route map. Each feature branch adds its pages here (next: feature/quiz -> /quiz/:id).
 */
export default function App() {
  return (
    <Routes>
      <Route element={<RedirectIfAuthenticated />}>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Route>
      </Route>

      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="catalog" element={<CatalogPage />} />
          <Route path="catalog/:slug" element={<CourseDetailPage />} />
          <Route path="learn/:slug/:lessonId" element={<LessonPage />} />
          <Route path="forbidden" element={<ForbiddenPage />} />

          <Route element={<RequireAuth roles={['APPRENANT']} />}>
            <Route path="my-courses" element={<MyCoursesPage />} />
          </Route>
          <Route element={<RequireAuth roles={['FORMATEUR', 'ADMIN']} />}>
            <Route path="studio" element={<StudioPage />} />
            <Route path="studio/courses/:id" element={<CourseEditorPage />} />
          </Route>
          <Route element={<RequireAuth roles={['ADMIN']} />}>
            <Route path="admin" element={<AdminPage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
