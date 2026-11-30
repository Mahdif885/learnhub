# Script de démonstration

Démonstration de LearnHub en **12 minutes** environ, puis questions. Le fil conducteur : une apprenante, Nour, découvre la plateforme, suit un cours, pose une question, obtient son certificat ; le formateur, Sami, lui répond en direct et prépare son quiz avec l'IA ; l'administratrice surveille la plateforme.

---

## Préparation (la veille, puis 15 minutes avant)

**La veille**

- [ ] `git switch main` puis `docker compose --profile ai up -d --build` ; attendre que `docker compose ps` affiche le backend `healthy` et que le modèle Ollama soit téléchargé (`docker compose logs ollama`).
- [ ] Faire une répétition complète en suivant ce script, chronomètre en main.
- [ ] Préparer une adresse e-mail de démonstration accessible sur le poste (par exemple une adresse Gmail ouverte dans un onglet).
- [ ] Vérifier l'envoi des e-mails : `docker compose logs backend | findstr /i "mail"` doit montrer `E-mail sent` après une inscription. Plan B prêt (voir plus bas).

**15 minutes avant**

- [ ] Supprimer le compte de démonstration de la répétition, pour pouvoir le recréer :
  `docker compose exec postgres psql -U learnhub -d learnhub -c "DELETE FROM users WHERE email='ADRESSE_DEMO';"`
- [ ] Ouvrir **trois fenêtres** de navigateur, côte à côte si l'écran le permet :
  1. fenêtre normale : http://localhost:3000 (visiteur, puis apprenante) ;
  2. fenêtre privée : connectée en formateur (`formateur@learnhub.local` / `Formateur123!`) ;
  3. un onglet avec la boîte e-mail de démonstration.
- [ ] Zoom du navigateur à 110-125 % pour la salle ; thème clair.
- [ ] Préchauffer le modèle IA : dans la fenêtre formateur, ouvrir une leçon et poser une question au tuteur (la première réponse charge le modèle en mémoire).
- [ ] Couper les notifications du poste.
- [ ] Quiz en direct : noter l'adresse IPv4 du PC (`ipconfig`), vérifier depuis un téléphone sur le même Wi-Fi que `http://IP:3000/live` s'ouvre (sinon autoriser le port 3000 dans le pare-feu Windows, réseau privé). Prévoir un partage de connexion du téléphone si le Wi-Fi de la salle isole les appareils.

---

## Déroulé

### 1. Le visiteur (1 min 30)

| Action | À dire |
|---|---|
| Page d'accueil : faire défiler jusqu'aux cours, à Premium et aux questions fréquentes | « LearnHub est une plateforme de cours en ligne. Sans compte, on découvre les formations, les prix et le fonctionnement. » |
| **Catalogue** : trier par « Les mieux notés », filtrer « Gratuits » | « Le catalogue se recherche, se filtre et se trie ; les filtres restent dans l'adresse, on peut partager une recherche. » |
| Ouvrir **Introduction à React** : objectifs, programme avec aperçus gratuits, avis | « Chaque cours présente ce qu'on va apprendre, son programme et les avis de ceux qui l'ont suivi. » |
| Cliquer sur le nom du formateur | « Chaque formateur a une page publique : ses cours, sa note moyenne, ce que disent ses apprenants. » |

### 2. L'inscription avec confirmation (1 min 30)

| Action | À dire |
|---|---|
| **Créer un compte** apprenant avec l'adresse de démonstration | « À l'inscription, aucun compte n'est encore créé : on envoie d'abord un lien de confirmation. » |
| Page « Confirmez votre adresse e-mail » ; ouvrir l'onglet e-mail | « L'e-mail part réellement, par SMTP. Le lien est valable 24 heures et ne sert qu'une fois ; on n'en stocke que l'empreinte. » |
| Cliquer **Confirmer et créer mon compte** | « Le clic crée le compte et connecte directement. » |

### 3. Suivre un cours (2 min)

| Action | À dire |
|---|---|
| Revenir à Introduction à React, **S'inscrire gratuitement** | « L'inscription ouvre la première leçon. » |
| Leçon texte : montrer la mise en forme, **Marquer comme terminée** ; barre de progression | « La progression est suivie leçon par leçon ; les vidéos se marquent seules quand on les a presque toutes vues, et reprennent là où on s'est arrêté. » |
| Leçon **Les props** : sous le texte, l'**exercice pratique** ; **Lancer les tests** (échec), corriger le code, relancer (réussi, leçon terminée) | « Des exercices de code avec tests automatiques, comme sur les plateformes de programmation. Le code tourne dans le navigateur, dans un Web Worker isolé et coupé au bout de 3 secondes : une boucle infinie ne bloque rien. » Solution à taper : `function carte({ titre, duree = 60 }) { return \`${titre} : ${duree} min\`; }` |
| Onglet **Mes notes** : écrire une phrase, attendre « Enregistré » | « Des notes privées, enregistrées automatiquement ; sur une vidéo, on y insère le moment exact et on le rejoue d'un clic. » |

### 4. Questions-réponses en temps réel (2 min) — le moment fort

| Action | À dire |
|---|---|
| Fenêtre apprenante : onglet **Questions et réponses**, **Poser une question** (« Pourquoi utiliser une clé dans une liste ? ») | « Sous chaque leçon, les apprenants posent leurs questions. » |
| Fenêtre formateur : la cloche s'allume ; ouvrir **Questions**, puis **Répondre** | « Le formateur est notifié en direct, par WebSocket. Sa boîte rassemble les questions de tous ses cours. » |
| Écrire la réponse ; dans la fenêtre apprenante, la réponse apparaît **sans recharger**, avec le badge Formateur | « La réponse arrive en direct chez l'apprenante, et elle est notifiée. Le canal temps réel ne transporte aucun contenu : le navigateur recharge par l'API, qui vérifie les droits. » |
| Apprenante : **Marquer comme solution** | « La question passe en "Résolue" pour tous. » |
| Formateur : ouvrir la même leçon ; chez l'apprenante, « 1 autre personne suit cette leçon en ce moment » apparaît | « On voit qui étudie en même temps, sans savoir qui : seulement un nombre. » |

### 5. Le tuteur IA (1 min)

| Action | À dire |
|---|---|
| Bouton **Tuteur IA** : « Explique-moi les props avec un exemple » | « Un tuteur répond à partir du contenu du cours. Il tourne en local avec un modèle open source gratuit, Ollama ; on peut basculer sur l'API Claude avec une clé. Il ne voit jamais les questions des quiz et se coupe pendant un quiz. » |

| Onglet **Révision** sous la leçon : **Créer le résumé et les fiches**, puis retourner quelques fiches | « L'IA tire de la leçon un résumé, les points à retenir et des fiches question-réponse. C'est créé une fois et partagé : l'apprenant suivant l'a instantanément, et si le formateur modifie la leçon, les fiches sont signalées comme à mettre à jour. » |

### 6. Quiz et certificat (2 min)

| Action | À dire |
|---|---|
| Passer le quiz du module : choix unique, choix multiple, vrai/faux ; envoyer | « Correction immédiate, avec les explications du formateur. » |
| Ouvrir **Mes certificats** sur le compte de démonstration (`apprenant@learnhub.local`, cours déjà terminé) ou montrer un certificat prêt ; télécharger le PDF | « À 100 %, un certificat PDF est généré avec PDFBox : code unique, QR code. » |
| Scanner le QR code avec un téléphone, ou ouvrir le lien de vérification ; **Ajouter à LinkedIn** | « N'importe qui peut vérifier son authenticité, sans compte. » |

### 7. Le formateur prépare son cours (1 min 30)

| Action | À dire |
|---|---|
| Fenêtre formateur, page d'accueil : le bandeau, le bloc **À faire** | « Le formateur voit d'abord ce qui l'attend : questions sans réponse, brouillons à terminer, classes à venir, apprenants à relancer. » |
| **Créer avec l'IA** : saisir un sujet, **Proposer un plan** (pendant l'attente, parler de la suite), puis **Créer le brouillon** | « L'IA propose le plan du cours ; le formateur le corrige avant que quoi que ce soit soit enregistré. Le brouillon contient une leçon à rédiger par leçon prévue, et la liste "Prêt à publier ?" dit ce qui manque. » |
| **Mes formations**, ouvrir un cours : programme, glisser-déposer d'une leçon | « Modules, leçons vidéo, PDF ou texte, réorganisés à la souris ou au clavier. » |
| Ouvrir un quiz, **Générer avec l'IA**, 3 questions, **Générer** (pendant l'attente, parler de la suite) | « L'IA lit le texte des leçons et propose des questions. Celles qui n'ont pas exactement le bon nombre de bonnes réponses sont écartées automatiquement, et rien n'est enregistré avant que le formateur relise. » |
| Onglet **Statistiques** du cours | « Leçon par leçon, combien d'apprenants arrivent, terminent, et s'arrêtent. La plateforme signale l'étape où l'on perd le plus de monde : c'est là qu'il faut retravailler le cours. » |
| Résultats d'un quiz : **Analyse des questions** | « Pour chaque question, les réponses choisies et un indice de discrimination. La plateforme signale les questions trop faciles, trop difficiles, ou dont une mauvaise réponse attire trop : on juge les questions, jamais les apprenants. » |
| Ajouter les questions, montrer les onglets **Classes virtuelles** et **Annonces** | « Le formateur programme une visioconférence : chaque inscrit est prévenu, et son bouton "Rejoindre" s'ouvre 15 minutes avant. Il peut aussi écrire à tous ses inscrits, par notification et par e-mail. » |

### 7 bis. Quiz en direct en classe (1 min 30) — faire participer le jury

| Action | À dire |
|---|---|
| Dans l'éditeur du quiz, **Lancer en classe** ; saisir l'adresse IP du PC dans le champ (voir préparation) | « Un mode pour la classe : le formateur projette, les participants répondent depuis leur téléphone. » |
| Inviter le jury à scanner le QR code et à choisir un pseudo ; les pseudos apparaissent | « Pas de compte : un code à 6 chiffres et un pseudo suffisent. » |
| **Commencer**, laisser répondre, puis **Afficher les réponses** | « Le compteur avance en direct. À l'affichage, chacun voit sur son téléphone s'il a juste, et la classe voit la répartition. Volontairement, aucun point ni classement : on cherche ce qui est compris, pas un gagnant. » |
| **Voir le bilan** | « Le bilan donne, question par question, la part de réponses justes : ce qu'il faut reprendre au cours suivant. » |

### 8. Paiement et administration (1 min)

| Action | À dire |
|---|---|
| Apprenante : ouvrir le cours **SQL** (payant), **Acheter ce cours**, payer sur la page simulée | « Cours à l'unité ou abonnement Premium, avec Stripe en mode test, ou un paiement simulé pour la démonstration. L'accès n'est donné que lorsque le prestataire confirme le paiement. » |
| **Mes achats** : **Facture (PDF)** | « Chaque achat a sa facture PDF, générée avec PDFBox comme les certificats : numéro, montant HT, TVA à 19 % et total TTC. Elle indique clairement qu'il s'agit d'un paiement de test. » |
| Se connecter en `admin@learnhub.local` / `Admin123!` : tableau de bord | « L'administratrice voit le chiffre d'affaires, les questions sans réponse, les derniers avis, et peut modérer. » |

### 9. Arabe et anglais (30 s)

| Action | À dire |
|---|---|
| Bouton **FR** en haut, choisir **العربية** | « L'interface existe en français, en anglais et en arabe. En arabe, toute la mise en page se retourne de droite à gauche : menu à droite, flèches inversées. Le contenu des cours reste dans la langue du formateur, et chaque paragraphe garde son propre sens d'écriture. » |
| Revenir en français | Plan B : si une page n'est pas encore traduite, son texte reste en français ; les parcours principaux (accueil, connexion, catalogue, tableau de bord, leçon, quiz en direct) sont traduits. |

### Conclusion (30 s)

« LearnHub couvre tout le parcours : découvrir, s'inscrire, apprendre, être aidé, être évalué, être certifié. Côté technique : API JAX-RS avec Spring Boot, Spring Data JPA et PostgreSQL, WebSockets pour le temps réel, PDFBox pour les certificats et les factures, React pour l'interface en trois langues, le tout lancé par Docker Compose. 76 tests automatiques, des scénarios Selenium et une analyse d'accessibilité sur 54 écrans, en français, en anglais et en arabe. »

---

## Plans B

| Si… | Alors… |
|---|---|
| l'e-mail de confirmation n'arrive pas | dire que le SMTP est configurable ; mettre `MAIL_HOST=` (vide) dans `.env`, `docker compose up -d backend`, et montrer l'e-mail dans Mailpit (http://localhost:8025) ; ou passer à l'étape 3 avec `apprenant@learnhub.local` / `Apprenant123!` |
| la génération IA est lente (plus de 60 s) | continuer la démonstration et revenir au résultat ensuite ; sinon montrer des questions générées pendant la répétition |
| le tuteur ne répond pas | `docker compose --profile ai up -d`, puis passer ; le dire franchement : c'est un modèle local, il faut le démarrer |
| le temps réel ne s'affiche pas | recharger la page apprenante : la réponse est là (elle est enregistrée) ; vérifier l'indicateur « Temps réel actif » (point vert) en haut |
| une page affiche une erreur | ouvrir `docker compose logs backend --tail 50` ; continuer sur un autre écran |

---

## Questions probables du jury

| Question | Éléments de réponse |
|---|---|
| Pourquoi JAX-RS dans Spring Boot ? | imposé par le sujet ; Jersey sert l'API sous `/api`, Spring fournit l'injection, la sécurité, JPA et WebSocket. Les ressources sont enregistrées explicitement dans `JerseyConfig` |
| Comment est sécurisée l'API ? | JWT sans état ; règles par rôle (`@RolesAllowed`) et contrôles de propriété dans les services (`CourseAccess`) ; mot de passe chiffré (BCrypt) ; le jeton porte une empreinte du mot de passe, donc changer de mot de passe déconnecte partout ; connexion limitée après 5 échecs |
| Et le temps réel, qui peut écouter quoi ? | STOMP sur WebSocket, authentifié par le même JWT ; les abonnements sont contrôlés (sujets admin, activité d'un cours, questions d'une leçon réservées à qui peut l'ouvrir) ; les événements des questions ne contiennent pas le texte |
| Comment testez-vous ? | 56 tests unitaires ; 32 tests d'intégration sur une vraie base PostgreSQL (Testcontainers), dont un client STOMP et un faux serveur Stripe ; scénarios Selenium avec Page Objects ; analyse d'accessibilité axe sur 54 écrans, dans les trois langues ; CI GitHub Actions |
| Le code des exercices est-il vérifié par le serveur ? | non : il tourne dans le navigateur (Web Worker isolé, arrêté après 3 s), et le serveur fait confiance au résultat. Suffisant pour s'entraîner ; pour un examen noté, il faudrait exécuter le code côté serveur dans un bac à sable |
| Comment marche le temps réel du quiz en classe ? | l'écran du formateur reçoit les changements par WebSocket (sujet réservé au formateur) ; les téléphones, sans compte, interrogent l'API toutes les 1,5 s. Les sessions vivent en mémoire et ne comptent ni points ni classement |
| Les paiements sont-ils réels ? | non : Stripe en mode test ou paiement simulé. Vérification de la signature du webhook, objets relus auprès de Stripe, accès donné une seule fois. En euros, car Stripe ne prend pas le dinar ; pour la Tunisie, il faudrait une passerelle locale (Konnect, Flouci) |
| L'IA envoie-t-elle des données à l'extérieur ? | non par défaut : le modèle tourne en local (Ollama). Avec Claude, seul le contenu du cours et la question partent ; jamais les quiz |
| Que feriez-vous ensuite ? | codes promo, traduction complète de l'espace formateur et administration, rappels d'apprentissage, application mobile ; voir la comparaison avec Coursera et Udemy |
