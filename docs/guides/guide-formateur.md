# Guide du formateur

Ce guide explique comment créer un cours sur LearnHub, le proposer aux apprenants et les accompagner.

## Créer un compte formateur

1. Sur la page de connexion, choisissez **Créer un compte**.
2. Sous « Je souhaite », sélectionnez **Enseigner**.
3. Renseignez votre nom, votre adresse e-mail et un mot de passe (8 caractères minimum, avec une lettre et un chiffre).

Le menu **Mes formations** apparaît dans la barre latérale.

## Créer un cours

1. Ouvrez **Mes formations** puis **Nouveau cours**.
2. Saisissez un titre et un niveau, puis **Créer le cours**.

Le cours est créé en **brouillon** : vous seul (et les administrateurs) pouvez le voir.

### Créer un cours avec l'IA

Le bouton **Créer avec l'IA** (page d'accueil et **Mes formations**) prépare le plan du cours à votre place :

1. décrivez le **sujet**, le public visé si vous le souhaitez, le niveau et le nombre de modules, puis **Proposer un plan**. Avec le modèle local, comptez une à deux minutes ;
2. relisez le plan : titre, phrase d'accroche, description, modules et leçons. Corrigez les titres, retirez ce qui ne convient pas ;
3. **Créer le brouillon** : le cours est créé avec ses modules et une leçon texte par leçon prévue. Le résumé proposé est le point de départ de chaque leçon : le contenu reste à rédiger par vous.

Rien n'est enregistré avant la troisième étape, et le cours n'est jamais publié automatiquement. Une IA peut se tromper : relisez toujours le plan.

## Construire le programme

Un cours est organisé en **modules** (les chapitres), qui contiennent des **leçons**.

- **Ajouter un module** : donnez-lui un titre et, si besoin, une courte description.
- **Ajouter une leçon** dans un module, en choisissant son type :
  - **Vidéo** : MP4, WebM ou Ogg. La durée est détectée automatiquement. Vous pouvez ajouter des notes affichées sous la vidéo.
  - **Document** : PDF, Word (.docx) ou PowerPoint (.pptx). Les PDF s'affichent directement dans la page ; les autres formats se téléchargent.
  - **Texte** : une leçon écrite. Laissez une ligne vide entre deux paragraphes.
- **Aperçu gratuit** : activez cette option sur une ou deux leçons pour que les visiteurs puissent les consulter avant de s'inscrire.

Les fichiers sont envoyés dès que vous les choisissez ; une barre indique la progression. Vous pouvez continuer à remplir le formulaire pendant l'envoi.

### Réorganiser

Faites glisser la poignée ⠿ à gauche d'un module ou d'une leçon pour changer l'ordre. Au clavier : placez le focus sur la poignée, appuyez sur **Espace**, déplacez avec les **flèches**, puis **Espace** pour déposer. L'ordre est enregistré immédiatement.

## Mettre en forme une leçon

Le contenu des leçons et les notes accompagnant les vidéos et documents acceptent la mise en forme **Markdown** :

| Vous écrivez | Vous obtenez |
|---|---|
| `## Titre` | un intertitre |
| `**important**` | du texte en gras |
| `- élément` | une liste à puces |
| `1. étape` | une liste numérotée |
| `` `git init` `` | du code dans une phrase |
| `> À retenir : …` | un encadré |
| trois accents graves ` ``` ` sur la ligne d'avant et d'après, avec le langage (`` ```python ``) | un bloc de code coloré, avec un bouton pour le copier |

Le bouton **Aperçu**, au-dessus du champ, montre la leçon telle que les apprenants la verront. Un texte sans aucune mise en forme reste affiché tel quel.

## Créer un quiz

Dans le programme, cliquez sur **Ajouter un quiz** sous le module concerné.

**Paramètres**

- **Seuil de réussite** : pourcentage minimum pour réussir (70 % par défaut).
- **Durée** : en minutes. Laissez vide pour un quiz sans limite de temps. À la fin du temps, les réponses de l'apprenant sont envoyées automatiquement.
- **Tentatives autorisées** : 3 par défaut. Laissez vide pour un nombre illimité.
- **Mélanger l'ordre des questions** : chaque apprenant reçoit les questions dans un ordre différent.
- **Montrer la correction après l'envoi** : l'apprenant voit les bonnes réponses et vos explications.

**Questions**

- **Choix unique** : une seule bonne réponse (bouton rond).
- **Choix multiple** : cochez toutes les bonnes réponses. La question ne rapporte ses points que si l'apprenant coche exactement les bonnes, ni plus ni moins.
- **Vrai ou faux** : sélectionnez la bonne des deux réponses.

Ajoutez une **explication** : elle s'affiche dans la correction. Les flèches ↑ ↓ changent l'ordre des questions.

Cliquez sur **Créer le quiz**. Les erreurs (réponse manquante, bonne réponse non choisie…) s'affichent en rouge sous la question concernée.

**Après les premières tentatives**, pour que les notes déjà données restent justes, vous pouvez encore corriger le texte des questions et des réponses, les explications et l'ordre, mais plus ajouter, supprimer ou modifier les bonnes réponses.

### Générer des questions avec l'IA

Dans l'éditeur de quiz, **Générer avec l'IA** propose des questions à partir du contenu du module : texte des leçons, contenu des PDF et notes des vidéos.

1. Choisissez le nombre de questions (1 à 10), les types autorisés et, si vous voulez, une consigne (« insister sur les cas d'erreur »).
2. Cliquez sur **Générer**. Avec le modèle local gratuit, comptez une à deux minutes.
3. Relisez les propositions : chacune montre ses réponses, la bonne réponse et l'explication. Décochez celles que vous ne gardez pas, puis **Ajouter**.

Les questions rejoignent l'éditeur, où vous pouvez les modifier ; rien n'est enregistré avant **Enregistrer le quiz**. Les propositions incomplètes (sans bonne réponse, ou déjà présentes dans le quiz) sont écartées automatiquement. Vérifiez toujours les bonnes réponses : l'IA peut se tromper. Le bouton n'apparaît que si le modèle d'IA est démarré.

## Suivre les résultats d'un quiz

L'icône de graphique à côté d'un quiz, dans le programme, ouvre ses **résultats** :

- nombre de tentatives et d'apprenants, score moyen, part des apprenants qui ont réussi ;
- l'**analyse des questions** : pour chaque question, la part de bonnes réponses et le nombre de fois où chaque réponse a été choisie ;
- à partir de 6 tentatives notées, un **indice de discrimination** (de −1 à +1) : il compare la meilleure moitié des tentatives à l'autre moitié. Proche de +1, la question est surtout réussie par ceux qui réussissent le quiz ; proche de 0, elle ne départage pas ;
- des **alertes** sur les questions à revoir : « Très facile », « Très difficile », « Mauvaise réponse très choisie » (elle révèle une confusion ou un énoncé ambigu), « Ne départage pas ». Seules les questions sont jugées : il n'y a aucun classement des apprenants ;
- la liste des tentatives, avec le score de chaque apprenant.

La page se met à jour toute seule quand un apprenant envoie ses réponses.

## Votre tableau de bord

La page **Accueil** montre comment se portent vos cours, mise à jour en direct :

- en haut, trois raccourcis : **Nouveau cours**, **Créer avec l'IA** et **Questions** ;
- le bloc **À faire** : vos classes virtuelles à venir (avec le bouton pour ouvrir la salle), les questions d'apprenants sans réponse, vos brouillons à terminer et les apprenants à relancer ;
- les totaux : cours publiés, apprenants, progression moyenne, cours terminés, taux de réussite aux quiz, **ventes** et chiffre d'affaires de vos cours. Une notification vous prévient à chaque vente ;
- le graphique des **inscriptions par semaine** sur les 8 dernières semaines (le tableau des valeurs est lisible par les lecteurs d'écran) ;
- l'**activité récente** : inscriptions, quiz envoyés, cours terminés ;
- un tableau par cours : inscrits, apprenants actifs sur 7 jours, progression moyenne, part qui a terminé, réussite aux quiz. Cliquez sur un titre pour ouvrir ses apprenants, sur **Statistiques** pour voir où ils s'arrêtent ;
- les **apprenants à relancer** : inscrits à un cours non terminé et sans activité depuis plus de 7 jours. **Écrire** ouvre un e-mail prérempli.

La cloche en haut à droite garde toutes vos notifications, y compris celles reçues hors ligne.

## Suivre vos apprenants

L'onglet **Apprenants** d'un cours liste chaque inscrit avec sa progression, ses leçons terminées et quiz réussis, le temps passé, son score moyen, sa dernière visite et, s'il a terminé, le code de son certificat. La liste se met à jour en direct quand un apprenant avance.

## Répondre aux questions des apprenants

Les apprenants posent leurs questions sous les leçons. Vous recevez une notification pour chacune, et le menu **Questions** les rassemble pour tous vos cours :

- l'onglet **À répondre** liste celles qui n'ont encore ni votre réponse ni de solution ; **Toutes** les montre toutes ;
- **Répondre** ouvre la leçon sur la question. Votre réponse porte le badge **Formateur** et l'apprenant est prévenu ;
- vous pouvez marquer la réponse qui résout la question comme **solution**, et supprimer un message inapproprié sur vos cours.

## Programmer une classe virtuelle

L'onglet **Classes virtuelles** d'un cours sert à réunir vos apprenants en visioconférence :

1. **Programmer une classe** : un titre, la date et l'heure (dans votre fuseau horaire), la durée et, si vous le souhaitez, le programme ;
2. chaque inscrit reçoit une notification et retrouve la classe sur sa page d'accueil. Son bouton **Rejoindre** s'active 15 minutes avant le début ;
3. le jour venu, **Ouvrir la salle** (depuis l'onglet ou le bloc « À faire » de l'accueil) ouvre la salle Jitsi Meet dans un nouvel onglet.

Sur le service public meet.jit.si, la première personne qui entre doit se connecter avec un compte Google ou GitHub pour ouvrir la salle : ouvrez-la quelques minutes avant vos apprenants. Le nom de la salle est aléatoire, personne ne peut le deviner.

**Annuler la classe** la retire du tableau de bord des apprenants ; prévenez-les avec une annonce.

## Publier une annonce

L'onglet **Annonces** de l'éditeur (ou la section **Annonces du formateur** de la page du cours) permet d'écrire à tous les inscrits : nouvelle leçon, session en direct, correction… Chaque apprenant reçoit une notification ; cochez **Envoyer aussi par e-mail** pour le prévenir aussi par e-mail. Dix annonces par cours et par jour au maximum.

## Votre page publique

Chaque formateur a une page publique, ouverte depuis ses pages de cours : présentation, chiffres (cours, apprenants, note moyenne), compétences enseignées, cours publiés et derniers avis. Rédigez votre présentation dans **Mon profil** (menu de votre avatar), qui donne aussi le lien vers votre page.

## Le tuteur IA de vos cours

Vos apprenants peuvent poser des questions à un tuteur IA depuis les leçons (bouton **Tuteur IA**). Il répond à partir de ce que vous avez mis dans le cours :

- la description et le programme ;
- le texte des leçons de type texte et les notes des autres leçons ;
- le texte des documents PDF (un PDF scanné, fait d'images, ne donne aucun texte) ;
- pour les vidéos, seulement le titre : écrivez un résumé dans le champ **Notes pour les apprenants** de la leçon pour que le tuteur puisse en parler.

Les questions et réponses de vos quiz ne lui sont jamais transmises, et il refuse de donner les réponses. Vous pouvez l'essayer vous-même sur vos cours, même en brouillon.

## Les avis sur vos cours

Les apprenants qui ont commencé un de vos cours peuvent le noter (1 à 5 étoiles) et le commenter. Vous recevez une notification à chaque nouvel avis. La note moyenne s'affiche sur la page du cours et dans le catalogue. Vous ne pouvez pas noter vos propres cours.

## Informations du cours

Dans l'onglet **Informations** :

- **Résumé** : une ou deux phrases affichées dans le catalogue.
- **Description détaillée** : prérequis, public visé, déroulé (mise en forme Markdown acceptée).
- **Ce que les apprenants vont apprendre** : un objectif par ligne, 8 au maximum. Ils s'affichent avec des coches en haut de la page du cours : formulez-les comme des actions (« Écrire une requête avec jointure »).
- **Compétences acquises** : séparées par des virgules, 12 au maximum. Elles apparaissent en étiquettes cliquables et la recherche du catalogue les prend en compte.
- **Niveau, catégorie, langue** : servent de filtres dans le catalogue.
- **Prix** : laissez vide pour un cours gratuit, ou indiquez un prix en euros (0,50 € au minimum). Un apprenant déjà inscrit quand le cours devient payant garde son accès. Les abonnés Premium ont accès à tous les cours payants.
- **Image de couverture** : PNG, JPEG ou WebP, idéalement 1200 × 675. Sans image, une couverture est générée à partir du titre.

Cliquez sur **Enregistrer les modifications**.

## Publier

Tant que le cours est en brouillon, la liste **Prêt à publier ?** montre neuf points. Deux sont **obligatoires** et bloquent le bouton « Publier » : au moins une leçon, et un fichier pour chaque leçon vidéo ou document. Les sept autres sont des conseils (phrase d'accroche, description, image, catégorie, trois objectifs, un quiz, une leçon en aperçu gratuit) ; chaque point à faire indique l'onglet où le compléter.

Cliquez sur **Publier le cours**. Le cours apparaît alors dans le catalogue. **Voir la page** montre le cours tel que les apprenants le verront.

Quand un apprenant s'inscrit, une notification apparaît en direct dans votre tableau de bord.

**Repasser en brouillon** retire le cours du catalogue. Les apprenants inscrits restent inscrits, avec leur progression, mais n'accèdent plus aux leçons tant que le cours n'est pas republié.

## Supprimer

Un cours peut être supprimé tant que personne n'y est inscrit (onglet **Informations**, en bas). Sinon, repassez-le en brouillon.
