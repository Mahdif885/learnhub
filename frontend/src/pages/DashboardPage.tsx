import { useAuth } from '../auth/AuthContext';
import { AdminDashboard } from '../components/dashboard/AdminDashboard';
import { LearnerDashboard } from '../components/dashboard/LearnerDashboard';
import { TrainerDashboard } from '../components/dashboard/TrainerDashboard';

/** Home page: one dashboard per role. */
export function DashboardPage() {
  const { user } = useAuth();
  if (!user) return null;
  if (user.role === 'APPRENANT') return <LearnerDashboard firstName={user.firstName} />;
  if (user.role === 'FORMATEUR') return <TrainerDashboard firstName={user.firstName} />;
  return <AdminDashboard firstName={user.firstName} />;
}
