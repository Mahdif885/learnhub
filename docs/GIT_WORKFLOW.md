# Workflow Git

```
main ──●─────────────────────────●──────────  versions stables (jalons, soutenance)
        \                       /
develop  ●──●──────●──────●────●────────────  intégration, toujours fonctionnelle
             \    /  \   /
feature/auth  ●──●    \ /
feature/courses        ●
```

| Branche | Contenu |
|---|---|
| `main` | uniquement des versions qui démarrent et passent les tests |
| `develop` | intégration des fonctionnalités terminées |
| `feature/auth` | authentification, rôles, profil |
| `feature/courses` | catalogue, cours, modules, leçons, upload, glisser-déposer |
| `feature/quiz` | création de quiz, tentatives, correction instantanée |
| `feature/progress-websocket` | inscriptions, progression, notifications temps réel |
| `feature/certificates` | génération PDFBox, téléchargement, vérification publique |
| `feature/dashboards` | statistiques apprenant, formateur, admin |
| `feature/ai-tutor` | tuteur IA des cours (modèle local Ollama ou API Claude), réponses en direct |
| `feature/course-page` | page de cours enrichie, avis et notes, partage du certificat sur LinkedIn |
| `feature/payments` | vente de cours et abonnement Premium (Stripe en mode test, ou paiement simulé) |
| `feature/lesson-qa` | questions et réponses sous les leçons, en temps réel ; boîte de questions du formateur |
| `feature/account` | profil, changement et oubli du mot de passe, confirmation de l'adresse e-mail, limite des tentatives de connexion |
| `feature/ai-quiz-generator` | génération de questions de quiz par l'IA à partir du contenu d'un module |
| `feature/catalog-extras` | tri du catalogue, pages publiques des formateurs, annonces de cours, modération des avis |
| `feature/learning-extras` | notes de leçon, cours similaires, FAQ, refonte du tableau de bord admin |
| `docs/new-features` | guides, référence de l'API et tests Selenium des nouvelles fonctionnalités |
| `test/e2e` | scénarios Selenium |
| `docs/guides` | guides utilisateurs, rapport d'utilisabilité, corrections d'accessibilité issues de l'audit |
| `devops/docker` | Docker Compose, CI |

## Cycle d'une fonctionnalité

```bash
git switch develop && git pull
git switch feature/quiz            # ou: git switch -c feature/xxx
# ... commits ...
git push -u origin feature/quiz
# Pull request feature/quiz -> develop, la CI doit passer, puis merge
```

À chaque jalon : pull request `develop` → `main` et tag (`v0.2.0`, ...).

## Messages de commit

Format [Conventional Commits](https://www.conventionalcommits.org/) :

```
feat(quiz): correction instantanée des questions à choix multiple
fix(media): renvoyer 416 pour une plage hors fichier
test(e2e): scénario d'inscription formateur
docs(guides): guide de création de cours
```
