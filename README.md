# LearnHub – Plateforme de cours en ligne (LMS)

Système de gestion de l'apprentissage pour formateurs et apprenants : création de cours (vidéos, documents, modules), quiz corrigés automatiquement, suivi de progression en temps réel et certificats PDF personnalisés.

Aussi : questions-réponses en direct sous chaque leçon, présence en direct (« 2 autres personnes suivent cette leçon »), tuteur IA, résumé et fiches de révision par IA, exercices de code JavaScript avec tests exécutés dans le navigateur, quiz en direct en classe (QR code, participation depuis un téléphone sans compte), statistiques d'abandon leçon par leçon pour le formateur, paiements (Stripe en mode test) avec factures PDF, interface en français, anglais et arabe (de droite à gauche).

| Couche | Technologies |
|---|---|
| API | Java 21, Spring Boot 3.5, **JAX-RS (Jersey)**, Spring Security + JWT |
| Persistance | **Spring Data JPA**, **PostgreSQL 16** |
| Fichiers | MinIO (stockage compatible S3), streaming vidéo avec requêtes Range |
| Temps réel | **WebSocket** (STOMP) |
| Certificats | **PDFBox** 3 + QR code (ZXing) |
| Frontend | **React** 19, TypeScript, Vite, MUI, TanStack Query, React Hook Form + Zod |
| Tests | JUnit 5, Testcontainers, **Selenium** (Page Objects) |
| Déploiement | **Docker Compose**, GitHub Actions |

## Démarrage rapide (Docker)

Prérequis : Docker Desktop, démarré.

Linux, macOS ou Git Bash :

```bash
cp .env.example .env
docker compose up -d --build
```

Windows (invite de commandes ou PowerShell) :

```bat
copy .env.example .env
docker compose up -d --build
```

Le premier build télécharge les dépendances et prend plusieurs minutes. L'application est prête quand `docker compose ps` affiche `healthy` pour le backend. En cas de problème : `docker compose logs backend`.

| Service | URL |
|---|---|
| Application | http://localhost:3000 |
| API | http://localhost:8080/api (ex. `/api/health`) |
| Console MinIO | http://localhost:9001 (learnhub / learnhub-secret) |
| Boîte e-mail de test (Mailpit) | http://localhost:8025 |
| PostgreSQL | localhost:5432 (learnhub / learnhub) |

Comptes de démonstration créés au premier démarrage :

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@learnhub.local | Admin123! |
| Formateur | formateur@learnhub.local | Formateur123! |
| Apprenant | apprenant@learnhub.local | Apprenant123! |

Deux autres comptes formateurs, `leila.haddad@learnhub.local` et `karim.mansouri@learnhub.local` (mot de passe `Formateur123!`), portent une partie des cours de démonstration.

Sept cours publiés sont insérés, avec des leçons rédigées et des quiz : Introduction à React, Git et GitHub (avec une leçon vidéo et une leçon PDF), Python pour l'analyse de données, Comprendre l'intelligence artificielle, SQL, Concevoir des interfaces accessibles, et Docker. Leur contenu est dans [`backend/src/main/resources/seed/demo-courses.json`](backend/src/main/resources/seed/demo-courses.json). Au démarrage, les cours de démonstration manquants sont ajoutés même à une base existante ; mettre `SEED_DATA=false` pour ne rien insérer.

## Tuteur IA (optionnel)

Un assistant répond aux questions des apprenants à partir du contenu du cours, depuis les leçons.

**Gratuit, en local (par défaut)** : un modèle open source (`qwen2.5:3b`) tourne dans Docker avec Ollama, sans clé ni coût, et aucune donnée ne quitte la machine.

```bash
docker compose --profile ai up -d
```

Le premier démarrage télécharge le modèle (environ 2 Go) : le bouton **Tuteur IA** apparaît dans les leçons une fois le téléchargement terminé (`docker compose logs -f ollama` pour suivre). Il faut environ 4 Go de mémoire libre pour Docker. Sur un processeur sans carte graphique, une réponse prend de 10 à 40 secondes ; la première est plus lente, le temps de charger le modèle.

**API Claude (payant, meilleures réponses)** : dans `.env`, mettre `TUTOR_PROVIDER=claude` et une clé `ANTHROPIC_API_KEY`, puis `docker compose up -d`. Le service Ollama n'est alors plus nécessaire.

Le même modèle sert au bouton **Générer avec l'IA** de l'éditeur de quiz, qui propose des questions à partir du contenu d'un module, et à l'onglet **Révision** des leçons (résumé, points clés et fiches question-réponse, créés une fois puis partagés par tous les apprenants).

Sans le profil `ai` et sans clé, le tuteur et le générateur de questions sont simplement masqués.

## Quiz en direct en classe

Dans l'éditeur d'un quiz, **Lancer en classe** ouvre un écran à projeter avec un code à 6 chiffres et un QR code. Les participants ouvrent `/live` sur leur téléphone, sans compte. Un téléphone ne peut pas ouvrir « localhost » : sur l'écran du formateur, saisir l'adresse du PC sur le réseau (`ipconfig`, « Adresse IPv4 », par exemple `http://192.168.1.20:3000`). PC et téléphones doivent être sur le même Wi-Fi, et le port 3000 autorisé dans le pare-feu.

## Espace formateur : IA, analyse des quiz, classes virtuelles

- **Créer un cours avec l'IA** (`/studio/new-with-ai`) : le modèle du tuteur propose le plan d'un cours à partir d'un sujet ; le formateur le corrige, puis un brouillon est créé avec une leçon texte par leçon prévue. Demande le modèle d'IA (voir « Tuteur IA »).
- **Prêt à publier ?** : sur un brouillon, neuf points dont deux obligatoires (une leçon ; un fichier pour chaque vidéo ou document) qui bloquent la publication.
- **Analyse des questions** d'un quiz : réponses choisies, indice de discrimination et alertes à partir de 6 tentatives notées.
- **Classes virtuelles** : visioconférences Jitsi Meet programmées par cours, dans des salles au nom aléatoire. `LIVE_CLASS_BASE_URL` (par défaut `https://meet.jit.si`) désigne le serveur. Sur meet.jit.si, la première personne qui entre doit se connecter (compte Google ou GitHub) pour ouvrir la salle.

## E-mails (confirmation d'adresse, mot de passe oublié, annonces)

Docker Compose démarre **Mailpit**, un serveur d'e-mails de test : tout ce que LearnHub envoie y arrive, et rien ne sort de la machine. Ouvrez http://localhost:8025 pour lire les e-mails, par exemple après une inscription (lien de confirmation) ou un « Mot de passe oublié ? ».

Par défaut, un nouveau compte doit cliquer sur le lien reçu avant sa première connexion (`REQUIRE_EMAIL_VERIFICATION=true`). Mettre `false` dans `.env` pour connecter les nouveaux comptes tout de suite (un bandeau leur rappelle alors de confirmer leur adresse). Les tests Selenium de la CI tournent avec `false`.

Pour envoyer de vrais e-mails, renseigner dans `.env` un serveur SMTP : `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH=true`, `MAIL_STARTTLS=true` et `MAIL_FROM`. Sans serveur, les e-mails sont écrits dans le journal du backend (`docker compose logs backend`).

Avec Gmail : activer la validation en deux étapes du compte, créer un **mot de passe d'application** sur https://myaccount.google.com/apppasswords, puis dans `.env` : `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME` et `MAIL_FROM` = l'adresse Gmail, `MAIL_PASSWORD` = le mot de passe d'application (16 lettres), `MAIL_SMTP_AUTH=true`, `MAIL_STARTTLS=true`. Ne jamais committer `.env`.

## Paiements (cours payants et Premium)

Trois cours de démonstration sont payants : Python (24 €), SQL (19 €) et Docker (29 €). On y accède en achetant le cours ou avec **Premium** (9,90 € par mois, tous les cours payants).

**Par défaut, paiement simulé** : sans clé Stripe, une page de paiement intégrée remplace Stripe. Aucune donnée bancaire n'est saisie et aucun argent ne circule ; c'est le mode à utiliser pour la démonstration.

**Stripe en mode test** (facultatif) : créer un compte Stripe gratuit, copier la clé secrète **de test** (`sk_test_...`, sur https://dashboard.stripe.com/test/apikeys) dans `STRIPE_SECRET_KEY` du fichier `.env`, puis `docker compose up -d`. Le paiement se fait alors sur la vraie page Stripe Checkout, avec la carte de test `4242 4242 4242 4242`, une date future et n'importe quel code. Ne jamais mettre une clé `sk_live_` : le projet n'est pas prévu pour encaisser de l'argent.

Sans webhook, l'achat est confirmé au retour sur l'application et Premium est vérifié auprès de Stripe à son échéance. Pour recevoir aussi les événements Stripe en local (paiement confirmé onglet fermé, résiliation depuis Stripe) :

```bash
docker compose --profile stripe up -d stripe-cli
docker compose logs stripe-cli     # copier le secret whsec_... affiché
```

puis mettre ce secret dans `STRIPE_WEBHOOK_SECRET` et relancer `docker compose up -d`.

Les prix sont en euros : Stripe ne prend en charge ni le dinar tunisien ni les entreprises établies en Tunisie. Pour une mise en production en Tunisie, il faudrait une passerelle locale (Konnect, Flouci, ClicToPay) derrière la même interface.

## Développement local (sans Docker pour le code)

Lancer uniquement les dépendances, puis le backend et le frontend en mode développement :

```bash
docker compose up -d postgres minio

cd backend && mvn spring-boot:run          # http://localhost:8080
cd frontend && npm install && npm run dev  # http://localhost:5173 (proxy /api et /ws vers 8080)
```

Prérequis : JDK 21, Maven 3.9+, Node.js 22.

## Tests

```bash
# Backend : tests unitaires (*Test) + tests d'intégration (*IT, PostgreSQL via Testcontainers, Docker requis)
cd backend && mvn verify

# Frontend : lint + vérification des types + build
cd frontend && npm run lint && npm run build

# End-to-end Selenium avec Chrome local, application démarrée sur :3000
cd e2e && mvn test

# End-to-end avec le Chrome du conteneur Selenium (suivre en direct sur http://localhost:7900, mot de passe "secret")
docker compose --profile e2e up -d --build
cd e2e && mvn test -DseleniumUrl=http://localhost:4444 -DbaseUrl=http://frontend
```

Des captures d'écran de chaque scénario sont enregistrées dans `e2e/target/screenshots`.

## Structure

```
backend/    API Spring Boot (JAX-RS sous /api, WebSocket sous /ws)
  api/          ressources JAX-RS (endpoints)
  domain/       entités JPA
  repository/   Spring Data JPA
  service/      logique métier, stockage MinIO, notifications temps réel
  security/     JWT, utilisateur courant
  certificate/  génération PDF (PDFBox)
  config/       Jersey, sécurité, WebSocket, MinIO, données de démo
frontend/   application React
  api/          client HTTP (axios + JWT)
  auth/         contexte d'authentification, gardes de routes par rôle
  realtime/     connexion STOMP partagée
  layouts/ pages/ components/ theme/
e2e/        scénarios Selenium (Page Object pattern)
docs/       architecture, API, stratégie Git, guides, rapport d'utilisabilité
tools/      audit d'accessibilité automatisé
```

## Workflow Git

Voir [docs/GIT_WORKFLOW.md](docs/GIT_WORKFLOW.md) : `main` (versions stables), `develop` (intégration), une branche thématique par fonctionnalité.

## Documentation

- [Architecture et modèle de données](docs/ARCHITECTURE.md)
- [Référence de l'API](docs/API.md)
- [Reconstruction de l'espace formateur](docs/RECONSTRUCTION-ESPACE-FORMATEUR.md) : ce qui a été refait, et ce qui reste à vérifier
- [Guides utilisateurs](docs/guides/README.md) : formateur, apprenant, administrateur
- [Rapport d'utilisabilité et de retours](docs/rapport-utilisabilite.md)
- [Script de démonstration](docs/script-demo.md) : déroulé de 12 minutes, plans B et questions probables du jury

## Livrables du projet

| Livrable demandé | Où le trouver |
|---|---|
| Création et diffusion de cours (vidéos, documents, modules) | catalogue, éditeur de cours, lecteur de leçons ; [guide formateur](docs/guides/guide-formateur.md) |
| Quiz automatiques avec notation instantanée | éditeur et lecteur de quiz, correction, résultats ; [API Quiz](docs/API.md#quiz) |
| Suivi de progression, tableaux de bord, statistiques | progression par leçon et par cours, tableaux de bord apprenant, formateur et admin, mis à jour en temps réel (WebSocket) |
| Certificats PDF personnalisés | génération PDFBox avec QR code, page publique de vérification |
| Code commenté sur Git, branches thématiques | historique `feature/*` fusionné dans `develop` puis `main` ; [stratégie Git](docs/GIT_WORKFLOW.md) |
| Guides formateurs et apprenants | [docs/guides](docs/guides/README.md) |
| Tests E2E Selenium | [e2e/](e2e/) : inscription et connexion, parcours d'un cours jusqu'au certificat, passage d'un quiz, question sous une leçon et notes, mot de passe oublié, tri du catalogue et page formateur |
| docker-compose | [docker-compose.yml](docker-compose.yml) : PostgreSQL, MinIO, Mailpit, backend, frontend ; Ollama (profil `ai`), Stripe CLI (profil `stripe`), Selenium (profil `e2e`) |
| Rapport d'utilisabilité / feedback | [docs/rapport-utilisabilite.md](docs/rapport-utilisabilite.md) |

Au-delà du cahier des charges : questions et réponses sous les leçons en temps réel, notes de leçon, tuteur IA et génération de questions de quiz (modèle local gratuit), avis et notes des cours, cours payants et abonnement Premium (Stripe en mode test), annonces de cours, pages publiques des formateurs, confirmation d'adresse e-mail et mot de passe oublié, modération des avis.
