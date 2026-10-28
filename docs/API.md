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

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/health` | public | état de l'API |
| POST | `/auth/register` | public | inscription (`role` : `APPRENANT` ou `FORMATEUR`) → 201 `{token, expiresAt, user}` |
| POST | `/auth/login` | public | connexion → `{token, expiresAt, user}` |
| GET | `/auth/me` | connecté | profil de l'utilisateur courant |
| POST | `/media` | formateur, admin | upload `multipart/form-data`, champ `file` → 201 métadonnées |
| GET | `/media/{id}` | connecté | métadonnées d'un fichier |
| GET | `/media/{id}/content` | connecté | contenu, supporte `Range` (206) ; accepte `?access_token=` pour `<video src>` |

## Prévues (par branche)

| Branche | Endpoints |
|---|---|
| `feature/courses` | `GET /courses`, `GET /courses/{slug}`, `POST/PUT/DELETE /courses`, modules et leçons, `PATCH .../reorder`, `GET /categories` |
| `feature/quiz` | CRUD des quiz, `POST /quizzes/{id}/attempts` (démarrer), `POST /attempts/{id}/submit` (correction instantanée) |
| `feature/progress-websocket` | `POST /courses/{id}/enroll`, `PUT /lessons/{id}/progress`, `GET /me/enrollments` |
| `feature/certificates` | `GET /me/certificates`, `GET /certificates/{code}/pdf`, `GET /certificates/verify/{code}` (public) |
| `feature/dashboards` | `GET /trainer/stats`, `GET /admin/stats`, `GET/PATCH /admin/users` |
