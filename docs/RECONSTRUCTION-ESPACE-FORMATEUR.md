# Reconstruction du lot « espace formateur »

Le lot « espace formateur » (point 15 de l'historique et section 6.10 du document de passation) n'avait jamais été poussé sur GitHub : le commit `3e25a7d` (« Merge feature/trainer-space ») n'existe sur aucune branche du dépôt, et le PC qui le contenait n'était pas accessible. Le lot a donc été **réécrit** à partir de la description du document de passation, sur la branche `feature/trainer-space`, depuis `develop` (`f4704d5`).

Ce document dit ce qui a été refait, ce qui peut différer de la première version, et ce qui reste à vérifier.

## Ce qui a été refait

| Fonctionnalité | Backend | Frontend |
|---|---|---|
| Classes virtuelles | entité `LiveClass`, `LiveClassService`, `LiveClassResource`, `GET /me/live-classes`, notification `LIVE_CLASS_SCHEDULED`, réglage `LIVE_CLASS_BASE_URL` | onglet « Classes virtuelles » du cours, bloc « Classes virtuelles à venir » de l'accueil apprenant (traduit en anglais et en arabe) |
| Analyse des questions de quiz | `QuizQuestionAnalysis`, champs ajoutés à `GET /trainer/quizzes/{id}/results` | section « Analyse des questions » de la page de résultats |
| Liste « Prêt à publier ? » | `GET /trainer/courses/{id}/readiness`, publication refusée si un fichier manque | `PublishChecklist` dans l'éditeur de cours, bouton « Publier » bloqué |
| Créer un cours avec l'IA | `CourseOutlineParser`, `CourseOutlineService`, `POST /trainer/courses/outline` et `/from-outline` | page `/studio/new-with-ai` |
| Tableau de bord formateur | `upcomingClasses` dans `GET /trainer/dashboard` | bandeau, raccourcis, bloc « À faire », lien « Statistiques » par cours |

Tests ajoutés : `CourseOutlineParserTest`, `QuizQuestionAnalysisTest`, deux tests dans `LearningExtrasIT` (classes virtuelles ; plan vers brouillon et liste « Prêt à publier ? »), des vérifications dans `QuizFlowIT` (analyse des questions).

Documentation mise à jour : `README.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, guides formateur et apprenant, `docs/script-demo.md`, audit d'accessibilité (`tools/a11y-audit`).

## Ce qui peut différer de la première version

La première version n'a pas pu être consultée. Le comportement suit la description de la passation ; les détails ont été choisis à nouveau :

- les neuf points de la liste « Prêt à publier ? » (seuls les deux obligatoires étaient décrits) ;
- les seuils des alertes de l'analyse des questions : 95 % (trop facile), 30 % (trop difficile), 40 % (mauvaise réponse très choisie), indice inférieur à 0,1 (ne départage pas) ;
- les limites : 20 classes à venir par cours, classes de 15 minutes à 4 heures, 10 plans d'IA par heure, 2 à 6 modules demandés ;
- la mise en page des écrans et leurs textes ;
- le nom et la forme exacte des champs JSON.

## Vérifications

Le lot a d'abord été écrit sans pouvoir être compilé. Il a ensuite été vérifié par la CI GitHub Actions du dépôt `Mahdif885/learnhub` (30 novembre 2026), qui est verte sur les trois étapes :

| Étape | Résultat |
|---|---|
| Backend : `mvn verify` | 56 tests unitaires et 32 tests d'intégration passent |
| Frontend : ESLint, `tsc -b`, `vite build` | passent |
| Selenium sur la pile Docker complète | 10 scénarios passent |

Corrections faites pendant ces vérifications :

- une icône MUI qui n'existe pas (`CheckCircleOutline`) remplacée par `CheckCircle` ;
- **deux scénarios Selenium échouaient déjà sur `develop`**, avant ce lot :
  - après une connexion, les bulles du gestionnaire de mots de passe de Chrome (« enregistrer le mot de passe », « mot de passe compromis ») recouvraient le coin supérieur droit et avalaient les clics : le bouton « Nouveau cours » ne recevait aucun événement. Le gestionnaire est désactivé dans `BaseE2ETest` ;
  - la déconnexion depuis la racine affiche la page d'accueil publique, pas `/login` : le test attendait encore `/login` ;
- le scénario de publication remonte en haut de page avant de cliquer sur « Publier » (la liste « Prêt à publier ? » allonge l'éditeur, et la barre fixe recouvrait le bouton) ;
- chaque scénario Selenium écrit maintenant dans le journal l'adresse et le texte de la dernière page, et les erreurs de la console du navigateur.

## Reste à vérifier à la main

- L'**audit d'accessibilité** (`python tools/a11y-audit/audit.py 390 light`, puis `dark`, puis 1280) sur les nouveaux écrans : il n'est pas lancé par la CI.
- La **création de cours avec l'IA** avec le modèle local réel : temps de réponse et qualité du JSON.
- Une **classe virtuelle** de bout en bout sur meet.jit.si.
- La vidéo de démonstration et le rapport d'utilisabilité (nombre d'écrans) ne tiennent pas compte de ces nouveaux écrans.
