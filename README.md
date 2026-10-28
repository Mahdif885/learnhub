# LearnHub – Plateforme de cours en ligne (LMS)

Système de gestion de l'apprentissage pour formateurs et apprenants : création de cours (vidéos, documents, modules), quiz corrigés automatiquement, suivi de progression en temps réel et certificats PDF personnalisés.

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

Prérequis : Docker Desktop.

```bash
cp .env.example .env
docker compose up -d --build
```

| Service | URL |
|---|---|
| Application | http://localhost:3000 |
| API | http://localhost:8080/api (ex. `/api/health`) |
| Console MinIO | http://localhost:9001 (learnhub / learnhub-secret) |
| PostgreSQL | localhost:5432 (learnhub / learnhub) |

Comptes de démonstration créés au premier démarrage :

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@learnhub.local | Admin123! |
| Formateur | formateur@learnhub.local | Formateur123! |
| Apprenant | apprenant@learnhub.local | Apprenant123! |

Un cours d'exemple publié (« Introduction à React », 2 modules, 1 quiz) est aussi inséré.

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
docs/       architecture, API, stratégie Git
```

## Workflow Git

Voir [docs/GIT_WORKFLOW.md](docs/GIT_WORKFLOW.md) : `main` (versions stables), `develop` (intégration), une branche thématique par fonctionnalité.

## Documentation

- [Architecture et modèle de données](docs/ARCHITECTURE.md)
- [Référence de l'API](docs/API.md)
- Guides formateur et apprenant : `docs/guides/` (rédigés au fil des fonctionnalités)
