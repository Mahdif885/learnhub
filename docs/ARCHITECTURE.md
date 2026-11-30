# Architecture

## Vue d'ensemble

```mermaid
flowchart LR
    B[Navigateur<br/>React] -->|HTTPS /api| N[nginx<br/>frontend]
    B -->|WebSocket /ws<br/>STOMP + JWT| N
    N -->|/api/*| J[Jersey JAX-RS]
    N -->|/ws| W[Spring WebSocket<br/>broker STOMP]
    subgraph Backend [Spring Boot]
        J --> S[Services]
        W --> S
        S --> R[Spring Data JPA]
        S --> P[PDFBox<br/>certificats]
    end
    R --> DB[(PostgreSQL)]
    S --> M[(MinIO<br/>vidéos, documents, PDF)]
```

- **Un seul point d'entrée** : nginx sert le build React et relaie `/api` et `/ws` vers le backend. Le navigateur ne voit qu'une origine.
- **Deux servlets dans le backend** : Jersey (JAX-RS) traite `/api/*` ; le `DispatcherServlet` de Spring MVC traite `/ws` (WebSocket) et `/actuator` (santé). C'est ce qui permet de respecter à la fois l'exigence JAX-RS et l'usage de Spring Data JPA.
- **Sans état** : authentification par JWT (en-tête `Authorization: Bearer`). Le même jeton authentifie la connexion STOMP (en-tête du frame CONNECT).
- **Fichiers hors base** : les vidéos et documents vont dans MinIO ; la base ne stocke que leurs métadonnées (`media_files`). Le streaming vidéo supporte les requêtes `Range` (lecture et déplacement dans la vidéo sans tout télécharger).

## Sécurité

| Mécanisme | Où |
|---|---|
| Hachage des mots de passe | BCrypt (`SecurityConfig`) |
| Jeton | JWT HS256, 24 h par défaut (`JwtService`) |
| Règles d'URL grossières | `SecurityConfig` (public : inscription, connexion, catalogue, vérification de certificat) |
| Règles fines par rôle | `@RolesAllowed("FORMATEUR")` sur les ressources JAX-RS |
| Propriété des données | vérifiée dans les services (un formateur ne modifie que ses cours) |
| Temps réel | `StompAuthChannelInterceptor` : JWT obligatoire, topics de tableau de bord réservés aux formateurs/admins |

## Modèle de données

```mermaid
erDiagram
    USERS ||--o{ COURSES : "enseigne"
    CATEGORIES ||--o{ COURSES : classe
    COURSES ||--o{ COURSE_MODULES : contient
    COURSE_MODULES ||--o{ LESSONS : contient
    COURSE_MODULES ||--o{ QUIZZES : evalue
    QUIZZES ||--o{ QUESTIONS : contient
    QUESTIONS ||--o{ CHOICES : propose
    MEDIA_FILES |o--o{ LESSONS : "vidéo / document"
    USERS ||--o{ ENROLLMENTS : "s'inscrit"
    COURSES ||--o{ ENROLLMENTS : ""
    ENROLLMENTS ||--o{ LESSON_PROGRESS : suit
    LESSONS ||--o{ LESSON_PROGRESS : ""
    USERS ||--o{ QUIZ_ATTEMPTS : passe
    QUIZZES ||--o{ QUIZ_ATTEMPTS : ""
    QUIZ_ATTEMPTS ||--o{ ATTEMPT_ANSWERS : contient
    ATTEMPT_ANSWERS }o--o{ CHOICES : selectionne
    ENROLLMENTS ||--o| CERTIFICATES : "donne droit à"
```

| Entité | Rôle |
|---|---|
| `User` | compte (rôle ADMIN, FORMATEUR ou APPRENANT) |
| `Course` → `CourseModule` → `Lesson` | contenu, ordonné par `position` (réordonnable par glisser-déposer) |
| `MediaFile` | métadonnées d'un fichier stocké dans MinIO |
| `Quiz` → `Question` → `Choice` | évaluation : choix unique, choix multiple, vrai/faux ; limite de temps, nombre de tentatives, seuil de réussite |
| `Enrollment` | inscription d'un apprenant à un cours + progression agrégée (%) |
| `LessonProgress` | leçon terminée ou non, position de lecture vidéo, temps passé |
| `QuizAttempt` → `AttemptAnswer` | tentative notée instantanément à la soumission |
| `Certificate` | code unique, PDF dans MinIO, vérifiable publiquement via QR code |
| `LiveClass` | classe virtuelle d'un cours : date, durée et nom aléatoire de la salle Jitsi Meet |

Le schéma est généré par Hibernate (`ddl-auto=update`) pendant le développement. Quand le modèle sera stabilisé, il passera sous migrations Flyway avec `ddl-auto=validate`.

## Tuteur IA

```
Leçon (React) ── POST /api/tutor/courses/{id}/messages ──> TutorService ── 202 {replyId}
                                                              │ règles : inscrit, pas de quiz en cours, limite horaire
                                                              │ contexte : TutorContextBuilder (texte des leçons, PDF via PDFBox)
                                                              ▼ après commit, thread virtuel
                                                       ChatModelClient ── OllamaClient (local, défaut)
                                                              │          └ ClaudeClient (API Claude)
          /user/queue/tutor  <── DELTA … DELTA, DONE ─────────┘ réponse enregistrée (tutor_messages)
```

- Le modèle est derrière une interface (`ChatModelClient`) : changer de fournisseur est une variable d'environnement.
- La réponse est diffusée morceau par morceau sur la connexion WebSocket déjà utilisée pour les notifications.
- Le contenu du cours est limité (16 000 caractères pour le modèle local, 120 000 pour Claude) ; avec Claude, il est mis en cache entre deux questions.
- Les quiz ne sont jamais envoyés au modèle ; le tuteur est refusé pendant une tentative en cours.

## Temps réel (STOMP)

| Destination | Abonnés | Contenu |
|---|---|---|
| `/user/queue/notifications` | chaque utilisateur | leçon terminée, quiz corrigé, certificat délivré |
| `/topic/courses/{id}/activity` | formateurs, admins | activité des apprenants d'un cours (tableau de bord formateur) |
| `/topic/admin/stats` | admins | statistiques globales |

Côté serveur, on publie via `RealtimeNotifier` ; côté client, via le hook `useSubscription(destination, callback)`.
