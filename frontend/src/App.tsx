import { Route, Routes } from 'react-router-dom';
import { QuestionsInboxPage } from './pages/QuestionsInboxPage';
import { TrainerProfilePage } from './pages/TrainerProfilePage';
import { ForgotPasswordPage } from './pages/account/ForgotPasswordPage';
import { ProfilePage } from './pages/account/ProfilePage';
import { ResetPasswordPage } from './pages/account/ResetPasswordPage';
import { VerifyEmailPage } from './pages/account/VerifyEmailPage';
import { CheckEmailPage } from './pages/account/CheckEmailPage';
import { RedirectIfAuthenticated, RequireAuth } from './auth/RequireAuth';
import { AppLayout } from './layouts/AppLayout';
import { AuthLayout } from './layouts/AuthLayout';
import { AdminPage } from './pages/AdminPage';
import { CatalogPage } from './pages/CatalogPage';
import { CertificatesPage } from './pages/CertificatesPage';
import { CourseDetailPage } from './pages/CourseDetailPage';
import { CourseEditorPage } from './pages/CourseEditorPage';
import { CourseWithAiPage } from './pages/CourseWithAiPage';
import { DashboardPage } from './pages/DashboardPage';
import { ForbiddenPage, NotFoundPage } from './pages/ErrorPages';
import { LessonPage } from './pages/LessonPage';
import { LoginPage } from './pages/LoginPage';
import { MyCoursesPage } from './pages/MyCoursesPage';
import { QuizEditorPage } from './pages/QuizEditorPage';
import { QuizPage } from './pages/QuizPage';
import { QuizResultsPage } from './pages/QuizResultsPage';
import { RegisterPage } from './pages/RegisterPage';
import { StudioPage } from './pages/StudioPage';
import { PaymentCancelPage } from './pages/payment/PaymentCancelPage';
import { PaymentReturnPage } from './pages/payment/PaymentReturnPage';
import { PremiumPage } from './pages/payment/PremiumPage';
import { PurchasesPage } from './pages/payment/PurchasesPage';
import { SimulatedCheckoutPage } from './pages/payment/SimulatedCheckoutPage';
import { VerifyCertificatePage } from './pages/VerifyCertificatePage';
import { LiveHostPage } from './pages/live/LiveHostPage';
import { LiveJoinPage } from './pages/live/LiveJoinPage';
import { LivePlayPage } from './pages/live/LivePlayPage';

/**
 * Route map. Each feature branch adds its pages here.
 */
export default function App() {
  return (
    <Routes>
      {/* Public: opened from the QR code of a certificate, no account needed */}
      <Route path="/certificates/verify" element={<VerifyCertificatePage />} />
      <Route path="/certificates/verify/:code" element={<VerifyCertificatePage />} />
      {/* Live classroom quiz: phones join without an account; the trainer's screen has no app frame (projected) */}
      <Route path="/live" element={<LiveJoinPage />} />
      <Route path="/live/:code" element={<LivePlayPage />} />
      <Route element={<RequireAuth roles={['FORMATEUR', 'ADMIN']} />}>
        <Route path="/studio/live/:code" element={<LiveHostPage />} />
      </Route>

      <Route element={<RedirectIfAuthenticated />}>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
        </Route>
      </Route>
      <Route element={<AuthLayout />}>
        <Route path="/verify-email" element={<VerifyEmailPage />} />
        <Route path="/check-email" element={<CheckEmailPage />} />
      </Route>

      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="catalog" element={<CatalogPage />} />
          <Route path="catalog/:slug" element={<CourseDetailPage />} />
          <Route path="trainers/:id" element={<TrainerProfilePage />} />
          <Route path="learn/:slug/:lessonId" element={<LessonPage />} />
          <Route path="learn/:slug/quiz/:quizId" element={<QuizPage />} />
          <Route path="forbidden" element={<ForbiddenPage />} />
          <Route path="premium" element={<PremiumPage />} />
          <Route path="purchases" element={<PurchasesPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="checkout/simulated/:purchaseId" element={<SimulatedCheckoutPage />} />
          <Route path="payment/return" element={<PaymentReturnPage />} />
          <Route path="payment/cancel" element={<PaymentCancelPage />} />

          <Route element={<RequireAuth roles={['APPRENANT']} />}>
            <Route path="my-courses" element={<MyCoursesPage />} />
            <Route path="certificates" element={<CertificatesPage />} />
          </Route>
          <Route element={<RequireAuth roles={['FORMATEUR', 'ADMIN']} />}>
            <Route path="studio" element={<StudioPage />} />
            <Route path="studio/new-with-ai" element={<CourseWithAiPage />} />
            <Route path="studio/courses/:id" element={<CourseEditorPage />} />
            <Route path="studio/quizzes/:quizId" element={<QuizEditorPage />} />
            <Route path="studio/quizzes/:quizId/results" element={<QuizResultsPage />} />
            <Route path="studio/questions" element={<QuestionsInboxPage />} />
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
