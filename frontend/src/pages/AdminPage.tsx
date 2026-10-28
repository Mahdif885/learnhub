import { PlannedFeature } from '../components/PlannedFeature';

export function AdminPage() {
  return (
    <PlannedFeature
      title="Administration"
      intro="Gestion des comptes et vue d'ensemble de la plateforme."
      branch="feature/dashboards"
      contents={[
        'Liste des utilisateurs, changement de rôle et désactivation',
        'Gestion des catégories',
        'Statistiques globales : inscriptions, taux de complétion, certificats délivrés',
      ]}
    />
  );
}
