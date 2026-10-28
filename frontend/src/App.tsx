import { Route, Routes } from 'react-router-dom';
import { RedirectIfAuthenticated, RequireAuth } from './auth/RequireAuth';
import { AppLayout } from './layouts/AppLayout';
import { AuthLayout } from './layouts/AuthLayout';
import { AdminPage } from './pages/AdminPage';
import { CatalogPage } from './pages/CatalogPage';
import { DashboardPage } from './pages/DashboardPage';
import { ForbiddenPage, NotFoundPage } from './pages/ErrorPages';
import { LoginPage } from './pages/LoginPage';
import { MyCoursesPage } from './pages/MyCoursesPage';
import { RegisterPage } from './pages/RegisterPage';
import { StudioPage } from './pages/StudioPage';

/**
 * Route map. Each feature branch adds its pages here:
 * feature/courses -> /catalog/:slug, /learn/:courseId ; feature/quiz -> /quiz/:id ; ...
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
          <Route path="forbidden" element={<ForbiddenPage />} />

          <Route element={<RequireAuth roles={['APPRENANT']} />}>
            <Route path="my-courses" element={<MyCoursesPage />} />
          </Route>
          <Route element={<RequireAuth roles={['FORMATEUR', 'ADMIN']} />}>
            <Route path="studio" element={<StudioPage />} />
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
