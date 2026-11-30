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
| GET | `/auth/me` | connecté | profil de l'utilisateur courant, avec `emailVerified` |
| POST | `/auth/forgot-password` | public | `{email}` → 204, que le compte existe ou non ; e-mail avec un lien d'une heure (3 par heure et par compte) |
| POST | `/auth/reset-password` | public | `{token, password}` → 204 ; lien à usage unique ; déconnecte les autres sessions |
| POST | `/auth/resend-verification` | public | `{email}` → 204, que le compte existe ou non ; renvoie le lien de confirmation (un par minute) |
| POST | `/auth/verify-email` | public | `{token}` → `{token, expiresAt, user}` : crée le compte d'une inscription en attente (ou confirme l'adresse d'un compte existant) et connecte son propriétaire ; lien valable 24 h, à usage unique |
| PUT | `/me/profile` | connecté | `{firstName, lastName, bio}` → l'utilisateur |
| PUT | `/me/password` | connecté | `{currentPassword, newPassword}` → `{token, expiresAt, user}` : nouveau jeton, les autres sessions sont déconnectées |
| POST | `/me/verification-email` | connecté | renvoie le lien de confirmation → 204 (un par minute) |

- **Confirmation obligatoire** (`REQUIRE_EMAIL_VERIFICATION=true`, le réglage par défaut avec Docker Compose) : l'inscription ne crée **pas** de compte. Elle enregistre une demande en attente (mot de passe déjà chiffré) et envoie le lien ; elle renvoie `{token: null, user: null, verificationRequired: true}`. Le compte n'est créé qu'au clic sur le lien (`/auth/verify-email`), qui connecte aussitôt son propriétaire. Une demande jamais confirmée expire au bout de 24 heures ; s'inscrire de nouveau la remplace (une fois par minute au plus). Avant confirmation, la connexion répond 403 avec `error: "EMAIL_NOT_VERIFIED"` (seulement avec le bon mot de passe). Les comptes de démonstration et ceux créés avant cette option sont considérés comme confirmés.
- **Connexion limitée** : 5 échecs sur un compte, ou 20 depuis une même adresse IP, en 15 minutes bloquent la connexion 15 minutes (429).
- Les jetons JWT portent une empreinte du mot de passe : en changer invalide tous les jetons émis avant.
- Les liens envoyés par e-mail contiennent un jeton aléatoire dont seule l'empreinte SHA-256 est stockée.

### Public

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/public/stats` | **public** | `{publishedCourses, learners, trainers, certificates}` pour la page d'accueil |
| GET | `/public/trainers/{id}` | **public** | page d'un formateur : présentation, `courseCount`, `learners`, `ratingAverage`, `ratingCount`, `skills`, `courses`, `reviews` (6 derniers avis commentés). 404 pour un apprenant ou un compte désactivé |

### Catalogue et apprentissage

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/categories` | public | catégories, triées par nom |
| GET | `/courses?q=&category=&level=&price=&sort=&page=0&size=12` | public | cours publiés ; `price` : `free` ou `paid` ; `sort` : `newest` (défaut), `popular` (le plus d'inscrits), `rating` (mieux notés, les cours sans avis en dernier), `price` (prix croissant) → `{content, page, size, totalElements, totalPages}` ; `q` cherche dans le titre, le résumé et les compétences ; chaque cours porte `ratingAverage`, `ratingCount` et `priceCents` (`null` : gratuit) |
| GET | `/courses/{slug}` | public | page du cours : résumé, description, `objectives`, `skills`, programme, `trainerStats` (cours publiés et apprenants du formateur), `enrolled`, `canEdit`, `progress` (si inscrit), `offer` (`{paid, priceCents, purchased, premium, canLearn}`, voir Paiements). Un brouillon renvoie 404 sauf à son formateur et aux admins |
| GET | `/courses/{slug}/related` | public | jusqu'à 3 cours publiés similaires : compétences communes (×2), même catégorie, puis les plus suivis |
| POST | `/courses/{id}/enroll` | apprenant | inscription → 201, ou 200 si déjà inscrit ; **402** pour un cours payant ni acheté ni couvert par Premium |
| GET | `/lessons/{id}` | connecté | contenu d'une leçon : 403 si la leçon n'est ni un aperçu gratuit, ni d'un cours suivi |
| PUT | `/lessons/{id}/progress` | apprenant inscrit | `{positionSeconds, secondsSpent, completed}` (tous facultatifs) → progression de la leçon et du cours |
| GET | `/lessons/{id}/note` | qui peut ouvrir la leçon | ma note privée sur la leçon (`content` vide s'il n'y en a pas) |
| PUT | `/lessons/{id}/note` | idem | `{content}` (10 000 caractères au plus) ; un contenu vide supprime la note |
| GET | `/lessons/{id}/study-aid` | qui peut ouvrir la leçon | fiches de révision par IA : `{available, stale, canGenerate, summary, keyPoints[], flashcards[{question, answer}], model, generatedAt}`. `available: false` tant que personne ne les a créées ; `stale` si la leçon a changé depuis |
| POST | `/lessons/{id}/study-aid` | qui peut ouvrir la leçon | crée (ou met à jour si la leçon a changé) le résumé, les points clés et les fiches à partir du seul texte de la leçon ; partagé par tous les apprenants. 400 si la leçon a moins de 300 caractères de texte, 409 si une création est en cours pour cette leçon, 429 au-delà de 10 par heure, 503 si le modèle est arrêté |
| GET | `/lessons/{id}/exercise` | qui peut ouvrir la leçon | exercice JavaScript de la leçon : `{exists, instructions, starterCode, tests, myCode, passed, solution}` ; `solution` seulement une fois réussi |
| PUT | `/lessons/{id}/exercise/submission` | qui peut ouvrir la leçon | `{code, passed}` : enregistre le code ; une première réussite (tests exécutés dans le navigateur) marque la leçon terminée pour un inscrit et reste acquise |
| GET | `/me/notes?courseId=` | connecté | mes notes d'un cours, dans l'ordre du programme |
| GET | `/me/enrollments` | connecté | mes cours, le plus récemment ouvert d'abord, avec `progressPercent`, `status` et `resumeLessonId` |

### Avis

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/courses/{id}/reviews` | public | `{average, count, distribution, items, mine, canReview, reason}` ; `distribution` : nombre d'avis par note, de 1 à 5 étoiles |
| PUT | `/courses/{id}/reviews/mine` | apprenant inscrit | `{rating: 1 à 5, comment?}` : écrire ou modifier mon avis |
| DELETE | `/courses/{id}/reviews/mine` | connecté | supprimer mon avis → 204 |

- Seuls les apprenants inscrits **qui ont commencé le cours** (progression supérieure à 0 %) peuvent le noter : chaque avis vient de quelqu'un qui l'a réellement suivi. Un formateur ne peut pas noter son propre cours (403, avec la raison dans `reason`).
- Un avis par apprenant et par cours ; l'auteur est affiché par son prénom et l'initiale de son nom.
- Le formateur reçoit une notification `REVIEW_CREATED` à chaque nouvel avis.

### Questions et réponses sous les leçons

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/lessons/{id}/questions?sort=recent\|votes` | qui peut ouvrir la leçon | `{items, canAsk, canModerate}` ; chaque question porte ses réponses, `votes`, `voted`, `resolved`, `answeredByTrainer` |
| POST | `/lessons/{id}/questions` | inscrit avec accès, formateur, admin | `{title, body}` → 201 |
| POST | `/questions/{id}/answers` | idem | `{body}` → 201 |
| POST | `/questions/{id}/vote` | idem, pas sur sa propre question | « J'ai la même question », bascule → `{votes, voted}` |
| POST | `/questions/{id}/answers/{answerId}/accept` | auteur de la question, formateur, admin | marque (ou retire) la solution |
| DELETE | `/questions/{id}` | auteur, formateur du cours, admin | → 204 |
| DELETE | `/questions/{id}/answers/{answerId}` | idem | → 204 |
| GET | `/questions/inbox?unanswered=true` | formateur, admin | questions de mes cours (de tous les cours pour un admin), les plus récentes d'abord ; `answered` si le formateur ou un admin a répondu ou si une solution est choisie |

- Auteurs affichés par leur prénom et l'initiale du nom ; le formateur du cours par son nom complet avec le badge `TRAINER`, les admins avec `ADMIN`.
- Notifications : `QUESTION_ASKED` au formateur, `QUESTION_ANSWERED` à l'auteur de la question.
- Temps réel : chaque changement est annoncé sur `/topic/lessons/{id}/questions` (voir plus bas).
- 30 messages (questions et réponses) par heure et par utilisateur.

### Annonces de cours

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/courses/{courseId}/announcements` | inscrits, formateur, admin | `{items, canPost}`, la plus récente d'abord ; `recipients` n'est donné qu'au formateur |
| POST | `/courses/{courseId}/announcements` | formateur du cours, admin | `{title, body, email}` → 201 ; notification `COURSE_ANNOUNCEMENT` à chaque inscrit, et e-mail si `email` ; 10 par cours et par jour |
| DELETE | `/courses/{courseId}/announcements/{id}` | formateur du cours, admin | → 204 |

### Classes virtuelles

Visioconférences dans des salles Jitsi Meet (`LIVE_CLASS_BASE_URL`, par défaut `https://meet.jit.si`) au nom aléatoire (`LearnHub-` et 16 caractères).

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/courses/{courseId}/live-classes` | apprenants du cours, formateur, admin | `{upcoming, past, canSchedule}` ; à venir : la plus proche d'abord ; passées : 20 au plus |
| POST | `/courses/{courseId}/live-classes` | formateur du cours, admin | `{title, description?, startsAt, durationMinutes}` (15 à 240 min, date à venir) → 201 ; notification `LIVE_CLASS_SCHEDULED` à chaque inscrit ; 20 classes à venir au plus par cours |
| DELETE | `/courses/{courseId}/live-classes/{id}` | formateur du cours, admin | annuler → 204 |
| GET | `/me/live-classes` | connecté | les classes à venir (ou en cours) des cours que je suis, 10 au plus |

`joinUrl` (adresse de la salle) est toujours donné au formateur. Un apprenant ne le reçoit qu'entre `joinableAt` (15 minutes avant le début) et la fin prévue : avant, le bouton « Rejoindre » est inactif.

### Création de cours (formateur, admin)

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/trainer/courses` | mes cours (admin : tous) |
| POST | `/trainer/courses` | créer un brouillon `{title, level, shortDescription, description, language, categoryId, estimatedDurationMinutes, thumbnailId, objectives?, skills?}` → 201 ; `objectives` : 8 au plus, `skills` : 12 au plus (absents : inchangés) |
| GET / PUT / DELETE | `/trainer/courses/{id}` | lire, modifier, supprimer (409 si des apprenants sont inscrits) |
| POST | `/trainer/courses/outline` | **IA** : plan d'un cours à partir de `{topic, audience?, level, modules}` (2 à 6 modules) → `{title, shortDescription, description, level, objectives, skills, modules: [{title, description, lessons: [{title, summary}]}], model}`. Rien n'est enregistré. 503 si le modèle est arrêté, 502 si sa réponse est inexploitable, 409 si une génération est en cours, 10 par heure |
| POST | `/trainer/courses/from-outline` | crée un brouillon à partir d'un plan relu (même forme) → 201 : les modules, et une leçon texte par leçon prévue, dont le texte commence par son résumé |
| GET | `/trainer/courses/{id}/readiness` | « Prêt à publier ? » : `{canPublish, done, total, items: [{key, required, done}]}`. 9 points : `HAS_LESSON` et `MEDIA_COMPLETE` (obligatoires), `SHORT_DESCRIPTION`, `DESCRIPTION`, `COVER`, `CATEGORY`, `OBJECTIVES` (3 au moins), `QUIZ`, `PREVIEW` |
| POST | `/trainer/courses/{id}/publish` | publier (400 si aucune leçon, ou si une leçon vidéo ou document n'a pas son fichier) |
| POST | `/trainer/courses/{id}/unpublish` | repasser en brouillon |
| POST | `/trainer/courses/{id}/modules` | ajouter un module `{title, description}` → 201 |
| PUT | `/trainer/courses/{id}/modules/order` | réordonner `{ids: [...]}` (chaque module une fois) |
| PUT / DELETE | `/trainer/modules/{id}` | modifier, supprimer (avec ses leçons et quiz) |
| POST | `/trainer/modules/{id}/lessons` | ajouter une leçon `{title, type, content, durationSeconds, preview, mediaId}` → 201 |
| PUT | `/trainer/modules/{id}/lessons/order` | réordonner les leçons du module |
| GET / PUT / DELETE | `/trainer/lessons/{id}` | lire (avec contenu), modifier, supprimer |
| GET · PUT · DELETE | `/trainer/lessons/{id}/exercise` | formateur du cours, admin | l'exercice de code de la leçon : `{instructions, starterCode, tests, solution}` |

Règles des leçons : `VIDEO` exige un `mediaId` vidéo, `DOCUMENT` un PDF/Word/PowerPoint, `TEXT` un `content`. Un formateur ne peut joindre que ses propres fichiers.

### Quiz

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| POST | `/trainer/modules/{id}/quizzes` | formateur, admin | créer un quiz (corps ci-dessous) → 201 |
| GET / PUT / DELETE | `/trainer/quizzes/{id}` | formateur, admin | lire (avec les bonnes réponses), enregistrer le quiz entier, supprimer (409 une fois passé) |
| GET | `/trainer/quizzes/{id}/results` | formateur, admin | tentatives, score moyen, taux de réussite, et l'**analyse de chaque question** : `successRate`, `answers`, `choices: [{choiceId, text, correct, picked, share}]`, `discrimination`, `alerts` |
| GET | `/quizzes/{id}` | connecté | règles, mes tentatives, `canStart`, `blockedReason` |
| POST | `/quizzes/{id}/attempts` | apprenant inscrit | démarrer une tentative (ou reprendre celle en cours) : questions sans les bonnes réponses, `deadline`, `serverTime` |
| GET | `/attempts/{id}` | auteur de la tentative | `{status, inProgress, result}` |
| POST | `/attempts/{id}/submit` | auteur de la tentative | `{answers: [{questionId, choiceIds}]}` → note et correction immédiates |

Corps d'un quiz :

```json
{
  "title": "Quiz : les fondamentaux",
  "description": null,
  "timeLimitSeconds": 600,
  "maxAttempts": 3,
  "passingScore": 70,
  "shuffleQuestions": false,
  "showCorrection": true,
  "questions": [
    {
      "id": null,
      "text": "React est principalement :",
      "type": "SINGLE_CHOICE",
      "points": 1,
      "explanation": "React est une bibliothèque centrée sur la couche vue.",
      "choices": [ { "id": null, "text": "Une bibliothèque", "correct": true }, { "id": null, "text": "Un framework backend", "correct": false } ]
    }
  ]
}
```

Règles :

- `SINGLE_CHOICE` : une seule bonne réponse. `MULTIPLE_CHOICE` : au moins une. `TRUE_FALSE` : deux réponses, une bonne.
- Notation tout ou rien : une question rapporte ses points si les réponses cochées sont exactement les bonnes.
- Avec une durée, les réponses arrivées plus de 30 s après la fin du temps sont refusées et la tentative est notée 0 (`EXPIRED`).
- Chaque tentative compte dans la limite, y compris celles expirées.
- Une fois le quiz passé par un apprenant, seuls les textes, les explications et l'ordre restent modifiables (`409` sinon), pour que les notes déjà données restent justes.

Analyse des questions (`/trainer/quizzes/{id}/results`) : `share` est la part des réponses à la question qui contiennent ce choix. À partir de `analysisFrom` tentatives notées (6) :

- `discrimination` : part de bonnes réponses dans la meilleure moitié des tentatives (selon le score au quiz) moins celle de l'autre moitié, de -1 à 1 ; la tentative du milieu est écartée si leur nombre est impair ;
- `alerts` : `TOO_EASY` (95 % de réussite ou plus), `TOO_HARD` (30 % ou moins), `STRONG_DISTRACTOR` (une mauvaise réponse choisie par 40 % des apprenants ou plus, et au moins autant que la bonne), `NOT_DISCRIMINATING` (indice inférieur à 0,1 pour une question ni trop facile ni trop difficile).

### Génération de questions par IA (formateur, admin)

| Méthode | Chemin | Description |
|---|---|---|
| POST | `/trainer/modules/{id}/quiz-drafts` | `{count: 1..10, types?, avoid?, focus?}` → `{questions, rejected, model}` : questions proposées à partir du texte des leçons et des PDF du module, au format de l'éditeur de quiz. Rien n'est enregistré |

- Même modèle que le tuteur (Ollama local par défaut), en mode JSON. 503 si le modèle ne répond pas, 400 si le module n'a pas assez de texte, 502 si aucune proposition n'est exploitable.
- Les propositions sont vérifiées : nombre de bonnes réponses selon le type, doublons et questions déjà présentes (`avoid`) écartés ; le vrai/faux est normalisé en « Vrai » / « Faux ».
- Une génération à la fois par formateur, 20 par heure.

### Progression

Un cours est fait d'**étapes** : ses leçons (terminées) et ses quiz (réussis au moins une fois). La progression est la part d'étapes faites. À 100 %, l'inscription passe à `COMPLETED`, définitivement : un cours terminé le reste même si le formateur ajoute une leçon ensuite.

Une vidéo est marquée terminée automatiquement quand l'apprenant en a regardé 90 % ; les autres leçons se marquent à la main. La position de lecture et le temps passé sont enregistrés toutes les 30 secondes et en quittant la page.

### Certificats

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/me/certificates` | connecté | mes certificats, le plus récent d'abord |
| GET | `/certificates/{code}/pdf` | titulaire, formateur du cours, admin | le PDF (`application/pdf`) |
| GET | `/certificates/verify/{code}` | **public** | `{code, learnerName, courseTitle, trainerName, issuedAt, finalScore}`, 404 si le code n'existe pas |

- Un certificat est délivré automatiquement quand un cours atteint 100 %, une seule fois par inscription. Les cours terminés avant l'arrivée des certificats reçoivent le leur à la première consultation de `/me/certificates`.
- Code au format `LH-2026-7KQ2MX9A` (sans 0/O ni 1/I, pour éviter les confusions à la lecture).
- Score final : moyenne des meilleurs scores obtenus à chaque quiz du cours ; absent pour un cours sans quiz.
- Le PDF est généré avec PDFBox au premier téléchargement puis conservé dans MinIO. Si le stockage est indisponible, il est généré à la volée.
- Le QR code du PDF pointe vers la page publique `/certificates/verify/{code}` de l'application (variable `PUBLIC_URL`).

### Paiements

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/payments/config` | **public** | `{provider, currency, premiumMonthlyCents}` ; `provider` : `stripe` ou `simulated` |
| POST | `/payments/checkout` | connecté | `{type: "COURSE", courseId}` ou `{type: "PREMIUM"}` → `{purchaseId, redirectUrl}` : la page de paiement Stripe, ou `/checkout/simulated/{id}` |
| POST | `/payments/confirm` | connecté | `{sessionId}` (retour de Stripe) ou `{purchaseId}` → l'achat ; interroge Stripe s'il est encore en attente |
| GET | `/payments/purchases/{id}` | acheteur | un achat (`status` : `PENDING`, `PAID`, `CANCELED`) |
| POST | `/payments/purchases/{id}/pay` | acheteur | paiement simulé ; 403 si Stripe est actif |
| POST | `/payments/purchases/{id}/cancel` | acheteur | abandon de la page de paiement → 204 |
| GET | `/payments/mine` | connecté | mes achats payés, le plus récent d'abord (cours et mois de Premium) |
| GET | `/payments/purchases/{id}/invoice` | acheteur | facture PDF (PDFBox) d'un achat payé : numéro `LH-<année>-<id>`, acheteur, désignation, montant HT, TVA à 19 % (taux normal tunisien, calculée à partir du prix TTC affiché) et total TTC. Bandeau « Document de démonstration » : paiements en mode test, sans valeur fiscale. 409 tant que le paiement n'est pas confirmé, 404 pour un autre utilisateur |
| GET | `/payments/subscription` | connecté | `{active, cancelAtPeriodEnd, currentPeriodEnd, monthlyCents, currency, provider}` |
| POST | `/payments/subscription/cancel` | connecté | arrêter le renouvellement : Premium reste actif jusqu'à `currentPeriodEnd` |
| POST | `/payments/subscription/resume` | connecté | reprendre le renouvellement |
| POST | `/payments/webhook` | **Stripe** | événements Stripe, signés (en-tête `Stripe-Signature`) ; 400 si la signature est invalide |

- Deux façons d'accéder à un cours payant : l'**acheter** (accès à vie) ou **Premium** (abonnement mensuel, tous les cours payants tant qu'il est actif). Les cours gratuits restent ouverts à tous.
- L'accès n'est jamais accordé sur la parole du navigateur : un achat passe à `PAID` seulement quand Stripe confirme la session (au retour sur `/payment/return`, ou par le webhook si l'onglet a été fermé). Les objets sont relus depuis l'API Stripe plutôt que lus dans l'événement. Un achat n'est traité qu'une fois.
- Sans clé Stripe, un **paiement simulé** intégré remplace Stripe : aucune donnée bancaire, aucun argent.
- Un apprenant déjà inscrit quand un cours devient payant garde son accès. Si Premium s'arrête, les cours suivis grâce à lui se verrouillent (la progression est conservée) jusqu'à un achat ou un nouvel abonnement.
- Le formateur et les admins ont toujours accès à leurs cours, sans payer. Le formateur reçoit `COURSE_SOLD` à chaque vente ; l'acheteur reçoit `PURCHASE_CONFIRMED` ou `PREMIUM_STARTED`.
- Prix en centimes, en euros par défaut (`PAYMENT_CURRENCY`) : Stripe ne prend pas en charge le dinar tunisien.

### Tuteur IA

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/tutor/status` | connecté | `{enabled, provider, model, maxQuestionLength}` ; `enabled` est faux si le tuteur est coupé ou si son modèle ne répond pas |
| GET | `/tutor/courses/{courseId}/messages` | inscrit au cours, formateur du cours, admin | ma conversation pour ce cours, la plus ancienne d'abord |
| POST | `/tutor/courses/{courseId}/messages` | idem | `{question, lessonId?}` → 202 `{question, replyId}` ; la réponse arrive sur `/user/queue/tutor` |
| DELETE | `/tutor/courses/{courseId}/messages` | idem | efface ma conversation → 204 |

- Le modèle reçoit la description et le programme du cours, le texte des leçons et le texte extrait des PDF (PDFBox), la leçon ouverte en premier. Les vidéos n'apparaissent que par leur titre. Les questions et réponses des quiz ne lui sont **jamais** envoyées, et il a pour consigne de ne pas donner de réponse de quiz.
- Refusé (409) pendant une tentative de quiz en cours dans le même cours, et tant que la réponse précédente n'est pas terminée.
- 30 questions par heure et par utilisateur par défaut (429 au-delà), questions de 2 000 caractères au plus.
- 503 si le tuteur est coupé ou si son modèle ne répond pas.
- Fournisseur (`TUTOR_PROVIDER`) : `ollama` par défaut, un modèle local gratuit (`qwen2.5:3b`) ; ou `claude`, l'API Claude avec une clé (`ANTHROPIC_API_KEY`).

### Temps réel (STOMP sur `/ws`)

| Destination | Événements |
|---|---|
| `/user/queue/notifications` | `ENROLLMENT_CREATED` (formateur), `QUIZ_GRADED` (apprenant), `QUIZ_SUBMITTED` (formateur), `COURSE_COMPLETED` (apprenant et formateur), `CERTIFICATE_ISSUED` (apprenant), `REVIEW_CREATED` et `COURSE_SOLD` (formateur), `PURCHASE_CONFIRMED` et `PREMIUM_STARTED` (apprenant), `QUESTION_ASKED` (formateur), `QUESTION_ANSWERED`, `COURSE_ANNOUNCEMENT`, `LIVE_CLASS_SCHEDULED` et `REVIEW_REMOVED` (apprenant) |
| `/topic/lessons/{id}/questions` | questions et réponses d'une leçon : `{type, lessonId, questionId}` avec `type` parmi `QUESTION_CREATED`, `QUESTION_DELETED`, `ANSWER_CREATED`, `ANSWER_DELETED`, `ACCEPTED`, `VOTED`. L'événement ne contient pas le texte : le client recharge la liste par l'API. Abonnement refusé si l'utilisateur ne peut pas ouvrir la leçon |
| `/topic/lessons/{id}/presence` | présence sur une leçon : `{lessonId, count}`, nombre de personnes (distinctes) qui ont la leçon ouverte, publié à chaque arrivée ou départ. Mêmes droits que les questions. Le client affiche « N autres personnes suivent cette leçon » |
| `/user/queue/tutor` | réponse du tuteur IA en cours d'écriture : `DELTA` (morceau de texte), `DONE` (message complet enregistré), `ERROR` (message lisible, rien n'est enregistré) ; chaque événement porte `replyId` et `courseId` |
| `/topic/courses/{id}/activity` | toute l'activité d'un cours, pour ses formateurs : inscriptions, leçons terminées (`LESSON_COMPLETED`), quiz envoyés, cours terminés |

### Fichiers

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| POST | `/media` | formateur, admin | upload `multipart/form-data`, champ `file` → 201 métadonnées |
| GET | `/media/{id}` | connecté | métadonnées d'un fichier |
| GET | `/media/{id}/content` | voir ci-dessous | contenu, supporte `Range` (206) ; accepte `?access_token=` pour `<video src>` |

Accès au contenu d'un fichier : public pour l'image de couverture d'un cours publié ; sinon l'auteur de l'upload, les admins, et les utilisateurs autorisés à ouvrir une leçon qui l'utilise.

### Tableaux de bord

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/me/dashboard` | connecté | apprenant : cours à reprendre, statistiques (cours en cours/terminés, leçons, temps, score moyen), cours en cours, 5 derniers quiz, certificats |
| GET | `/trainer/dashboard` | formateur, admin | `upcomingClasses` (classes virtuelles à venir de ses cours), totaux (dont ventes et chiffre d'affaires), statistiques par cours (inscrits, actifs sur 7 jours, progression moyenne, taux de réussite), apprenants inactifs, inscriptions par semaine (8 semaines). Un admin voit tous les cours |
| GET | `/trainer/courses/{id}/learners` | formateur du cours, admin | progression détaillée de chaque inscrit : étapes faites, temps passé, score moyen, code de certificat |
| GET | `/trainer/courses/{id}/funnel` | formateur du cours, admin | statistiques d'abandon : `{enrolled, finished, inactive, inactiveAfterDays, steps}` ; chaque étape (leçon ou quiz, dans l'ordre du cours) donne `reached`, `completed` (quiz réussi), `averageSeconds` (leçons) et `stoppedHere` : apprenants sans activité depuis 7 jours, cours non terminé, dont c'est la dernière étape touchée |

Un apprenant est « à relancer » s'il est inscrit à un cours non terminé sans activité depuis plus de 7 jours.

### Notifications

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/me/notifications?limit=20` | connecté | `{items, unreadCount}`, la plus récente d'abord |
| POST | `/me/notifications/read-all` | connecté | marque tout comme lu → 204 |

Chaque notification envoyée en temps réel (voir ci-dessous) est d'abord enregistrée : un utilisateur hors ligne la retrouve à sa prochaine connexion.

### Administration (admin)

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/admin/stats` | chiffre d'affaires (`revenueCents`), abonnés Premium (`premiumSubscribers`), comptes par rôle, cours publiés/brouillons, inscriptions, cours terminés, certificats, tentatives de quiz, nouveaux comptes et inscriptions par semaine |
| GET | `/admin/users?q=&role=&page=0&size=20` | recherche par nom ou e-mail, filtre par rôle, paginé |
| GET | `/admin/reviews?q=&page=0&size=20` | tous les avis, du plus récent au plus ancien ; `q` cherche dans le commentaire, le titre du cours et le nom de l'auteur |
| DELETE | `/admin/reviews/{id}?reason=` | retire un avis ; son auteur reçoit `REVIEW_REMOVED` avec le motif |
| PATCH | `/admin/users/{id}` | `{role?, enabled?}` ; un compte désactivé ne peut plus se connecter (403) |
| POST | `/admin/categories` | `{name}` → 201 ; 409 si le nom existe déjà (casse ignorée) |
| PUT | `/admin/categories/{id}` | renommer |
| DELETE | `/admin/categories/{id}` | 204 ; 409 si des cours l'utilisent |

- Un admin ne peut pas modifier son propre compte (400) : il ne peut donc pas se retirer ses droits par erreur.
- La plateforme garde toujours au moins un administrateur actif (409).

## Quiz en direct en classe

Sessions en mémoire (fin avec le cours, ou après 3 h sans activité). Aucun point ni classement : chacun voit s'il a juste, la classe voit la répartition des réponses.

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| POST | `/live/sessions` | formateur du cours, admin | `{quizId}` : ouvre une session, code à 6 chiffres. 400 si le quiz n'a pas de question ; 3 sessions ouvertes au plus par formateur |
| GET | `/live/sessions/{code}` | formateur qui l'a lancée | `{state: LOBBY\|QUESTION\|REVEAL\|ENDED, participants, answered, question (avec les bonnes réponses et les comptes), summary}` |
| POST | `/live/sessions/{code}/next` · `/reveal` · `/end` | idem | question suivante (fin après la dernière) ; fermer la question et montrer les réponses ; terminer |
| POST | `/live/sessions/{code}/participants/{id}/remove` | idem | retirer un participant (pseudo déplacé) et ses réponses |
| GET | `/live/play/{code}?participantId=` | **public** | la session vue d'un téléphone : question en cours sans les bonnes réponses ; après « reveal », les comptes, l'explication et `myResult` (`CORRECT`, `WRONG`, `NONE`). Interrogé toutes les 1,5 s |
| POST | `/live/play/{code}/join` | **public** | `{nickname}` (20 caractères) → `{participantId, nickname}` ; un pseudo déjà pris reçoit un numéro. 200 participants au plus |
| POST | `/live/play/{code}/answer` | **public** | `{participantId, questionIndex, choiceIds}` ; modifiable jusqu'à l'affichage des réponses, 409 ensuite |

Temps réel : l'écran du formateur s'abonne à `/topic/live/{code}` (`{code, version}` à chaque arrivée ou réponse), réservé au formateur de la session.

