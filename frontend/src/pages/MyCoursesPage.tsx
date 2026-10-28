import { PlannedFeature } from '../components/PlannedFeature';

export function MyCoursesPage() {
  return (
    <PlannedFeature
      title="Mes cours"
      intro="Les formations auxquelles vous êtes inscrit, avec votre avancement."
      branch="feature/progress-websocket"
      contents={[
        'Progression par cours et reprise de la dernière leçon',
        'Lecteur vidéo qui mémorise la position',
        'Historique des quiz et téléchargement des certificats',
      ]}
    />
  );
}
