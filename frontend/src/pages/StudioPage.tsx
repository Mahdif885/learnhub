import { PlannedFeature } from '../components/PlannedFeature';

export function StudioPage() {
  return (
    <PlannedFeature
      title="Mes formations"
      intro="Créez et organisez vos cours, puis suivez vos apprenants."
      branch="feature/courses, feature/quiz"
      contents={[
        'Création de cours, modules et leçons, réorganisés par glisser-déposer',
        'Upload de vidéos et de documents',
        'Éditeur de quiz : choix unique, choix multiple, vrai/faux, limite de temps',
        'Statistiques par cours mises à jour en temps réel',
      ]}
    />
  );
}
