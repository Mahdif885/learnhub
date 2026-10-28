# Référence de l'API

Base : `/api`. Corps en JSON. Les endpoints protégés exigent `Authorization: Bearer <jwt>`.

Toutes les erreurs ont la même forme :

```json
{
  "timestamp": "2026-10-28T15:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": { "email": "doit être une adresse électronique syntaxiquement correcte" }
}
```

## Disponibles

### Compte

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/health` | public | état de l'API |
| POST | `/auth/register` | public | inscription (`role` : `APPRENANT` ou `FORMATEUR`) → 201 `{token, expiresAt, user}` |
| POST | `/auth/login` | public | connexion → `{token, expiresAt, user}` |
| GET | `/auth/me` | connecté | profil de l'utilisateur courant |

### Catalogue et apprentissage

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/categories` | public | catégories, triées par nom |
| GET | `/courses?q=&category=&level=&page=0&size=12` | public | cours publiés, les plus récents d'abord → `{content, page, size, totalElements, totalPages}` |
| GET | `/courses/{slug}` | public | page du cours : résumé, description, programme, `enrolled`, `canEdit`. Un brouillon renvoie 404 sauf à son formateur et aux admins |
| POST | `/courses/{id}/enroll` | apprenant | inscription → 201, ou 200 si déjà inscrit |
| GET | `/lessons/{id}` | connecté | contenu d'une leçon : 403 si la leçon n'est ni un aperçu gratuit, ni d'un cours suivi |
| GET | `/me/enrollments` | connecté | mes cours, le plus récemment ouvert d'abord |

### Création de cours (formateur, admin)

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/trainer/courses` | mes cours (admin : tous) |
| POST | `/trainer/courses` | créer un brouillon `{title, level, shortDescription, description, language, categoryId, estimatedDurationMinutes, thumbnailId}` → 201 |
| GET / PUT / DELETE | `/trainer/courses/{id}` | lire, modifier, supprimer (409 si des apprenants sont inscrits) |
| POST | `/trainer/courses/{id}/publish` | publier (400 si aucune leçon) |
| POST | `/trainer/courses/{id}/unpublish` | repasser en brouillon |
| POST | `/trainer/courses/{id}/modules` | ajouter un module `{title, description}` → 201 |
| PUT | `/trainer/courses/{id}/modules/order` | réordonner `{ids: [...]}` (chaque module une fois) |
| PUT / DELETE | `/trainer/modules/{id}` | modifier, supprimer (avec ses leçons et quiz) |
| POST | `/trainer/modules/{id}/lessons` | ajouter une leçon `{title, type, content, durationSeconds, preview, mediaId}` → 201 |
| PUT | `/trainer/modules/{id}/lessons/order` | réordonner les leçons du module |
| GET / PUT / DELETE | `/trainer/lessons/{id}` | lire (avec contenu), modifier, supprimer |

Règles des leçons : `VIDEO` exige un `mediaId` vidéo, `DOCUMENT` un PDF/Word/PowerPoint, `TEXT` un `content`. Un formateur ne peut joindre que ses propres fichiers.

### Fichiers

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| POST | `/media` | formateur, admin | upload `multipart/form-data`, champ `file` → 201 métadonnées |
| GET | `/media/{id}` | connecté | métadonnées d'un fichier |
| GET | `/media/{id}/content` | voir ci-dessous | contenu, supporte `Range` (206) ; accepte `?access_token=` pour `<video src>` |

Accès au contenu d'un fichier : public pour l'image de couverture d'un cours publié ; sinon l'auteur de l'upload, les admins, et les utilisateurs autorisés à ouvrir une leçon qui l'utilise.

## Prévues (par branche)

| Branche | Endpoints |
|---|---|
| `feature/quiz` | CRUD des quiz, `POST /quizzes/{id}/attempts` (démarrer), `POST /attempts/{id}/submit` (correction instantanée) |
| `feature/progress-websocket` | `PUT /lessons/{id}/progress`, calcul du pourcentage, notifications |
| `feature/certificates` | `GET /me/certificates`, `GET /certificates/{code}/pdf`, `GET /certificates/verify/{code}` (public) |
| `feature/dashboards` | `GET /trainer/stats`, `GET /admin/stats`, `GET/PATCH /admin/users` |
