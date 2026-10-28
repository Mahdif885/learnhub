import { PlannedFeature } from '../components/PlannedFeature';

export function CatalogPage() {
  return (
    <PlannedFeature
      title="Catalogue"
      intro="Toutes les formations publiées, à parcourir et à filtrer."
      branch="feature/courses"
      contents={[
        'Recherche par titre et filtre par catégorie et niveau',
        'Fiche de cours : programme des modules, formateur, durée estimée',
        "Leçons d'aperçu gratuites et bouton d'inscription",
      ]}
    />
  );
}
