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

## À vérifier avant de fusionner dans `develop`

Ce lot a été écrit **sans pouvoir compiler ni lancer les tests** (les dépendances Maven et npm n'étaient pas téléchargeables dans l'environnement de travail). Rien n'a donc été exécuté. À faire sur un PC, dans l'ordre :

```bash
cd backend && mvn verify                                   # 56 tests unitaires, 32 tests d'intégration (Docker requis)
cd frontend && npx tsc -b && npx eslint src --max-warnings 0 && npx vite build
python tools/a11y-audit/audit.py 390 light                 # puis dark, et 1280 ; avec `vite preview --port 4173`
cd e2e && mvn test                                         # application démarrée sur :3000
```

Points à regarder de près :

- **Icônes MUI** : `VideocamOutlined`, `EventOutlined`, `EditNoteOutlined`, `PersonOffOutlined`, `RadioButtonUnchecked`, `WarningAmberOutlined`, `CheckCircleOutline` n'ont pas pu être vérifiées dans `node_modules/@mui/icons-material`.
- **Bouton « Publier »** : il reste inactif tant que la liste « Prêt à publier ? » dit qu'un point obligatoire manque. Les tests Selenium qui publient un cours juste après avoir ajouté une leçon peuvent devoir attendre que le bouton soit actif.
- **Date d'une classe virtuelle** : le navigateur envoie `startsAt` au format ISO ; c'est la première requête de l'API qui contient une date.
- **Base de données** : une nouvelle table `live_classes` est créée par Hibernate (`ddl-auto=update`). Aucune colonne n'est ajoutée aux tables existantes.
- **Création de cours avec l'IA** avec le modèle local réel : temps de réponse et qualité du JSON.
- La vidéo de démonstration et le rapport d'utilisabilité (nombre d'écrans) ne tiennent pas compte de ces nouveaux écrans.

Une fois les vérifications passées : `git checkout develop && git merge --no-ff feature/trainer-space`.
