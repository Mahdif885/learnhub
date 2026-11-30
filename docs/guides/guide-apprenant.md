# Guide de l'apprenant

Ce guide explique comment trouver un cours et le suivre sur LearnHub.

## La page d'accueil

Sans être connecté, la page d'accueil présente la plateforme : les dernières formations, le fonctionnement et les chiffres de la plateforme. **Créer un compte** et **Se connecter** sont en haut à droite.

## Créer un compte

1. Sur la page de connexion, choisissez **Créer un compte**.
2. Sous « Je souhaite », gardez **Suivre des cours**.
3. Renseignez votre nom, votre adresse e-mail et un mot de passe (8 caractères minimum, avec une lettre et un chiffre).

Un e-mail de confirmation vous est envoyé : votre compte n'est créé que lorsque vous cliquez sur son bouton **Confirmer et créer mon compte**, et vous êtes alors connecté. Avant cela, aucun compte n'existe : la page de connexion vous le rappelle et propose de **renvoyer l'e-mail** (un par minute). Le lien est valable 24 heures ; passé ce délai, inscrivez-vous de nouveau.

Sans serveur d'e-mails configuré, les e-mails arrivent dans la boîte de test Mailpit (http://localhost:8025). Si la plateforme est réglée sans confirmation obligatoire (`REQUIRE_EMAIL_VERIFICATION=false`), vous êtes connecté tout de suite et un bandeau vous rappelle de confirmer votre adresse.

## Votre compte

Le menu de votre avatar, en haut à droite, ouvre **Mon profil** :

- **Informations personnelles** : prénom, nom et une courte présentation ;
- **Adresse e-mail** : confirmée ou non, avec le bouton pour renvoyer le lien ;
- **Mot de passe** : saisissez l'actuel puis le nouveau. Vos autres appareils sont déconnectés et un e-mail vous prévient.

**Mot de passe oublié ?** Sur la page de connexion, ce lien vous envoie par e-mail un lien valable une heure pour en choisir un nouveau. Par sécurité, la page répond de la même façon que l'adresse ait un compte ou non.

Après 5 mots de passe erronés en 15 minutes, la connexion à ce compte est bloquée 15 minutes : utilisez « Mot de passe oublié ? » si besoin.

## Trouver un cours

Ouvrez le **Catalogue**. Vous pouvez :

- rechercher par mots-clés (titre, résumé ou compétences) ;
- filtrer par **catégorie**, **niveau** et **prix** (gratuits ou payants) ;
- **trier** : les plus récents, les plus suivis, les mieux notés ou par prix croissant.

Les filtres apparaissent dans l'adresse de la page : vous pouvez l'enregistrer ou la partager.

## La page d'un cours

Le catalogue et les pages de cours sont consultables **sans compte**. Une page de cours présente :

- la note moyenne et le nombre d'inscrits ;
- **ce que vous allez apprendre** et les **compétences** acquises (cliquez sur une compétence pour voir les autres cours qui l'enseignent) ;
- ce que le cours comprend : leçons, quiz notés, tuteur IA, certificat ;
- le **programme** complet : les leçons marquées **Aperçu gratuit** sont accessibles sans inscription, les autres portent un cadenas ;
- le formateur et les **avis des apprenants** ; son nom ouvre sa **page publique** : présentation, compétences enseignées, tous ses cours et ce qu'en disent les apprenants ;
- des **cours similaires**, en bas de page ;
- une fois inscrit, les **annonces du formateur** : nouvelle leçon, session en direct, correction… Vous êtes prévenu par une notification, et parfois par e-mail.

Pour un cours gratuit, cliquez sur **S'inscrire gratuitement** : la première leçon s'ouvre aussitôt.

## Les cours payants et Premium

Certains cours sont payants : leur prix s'affiche dans le catalogue et sur leur page. Les leçons en **Aperçu gratuit** restent ouvertes à tous. Pour suivre le reste, deux possibilités :

- **Acheter ce cours** : un paiement unique, et le cours est à vous pour toujours.
- **Premium** (menu **Premium**) : un abonnement mensuel qui ouvre tous les cours payants. Sur la page d'un cours payant, cliquez alors sur **S'inscrire avec Premium**.

Le paiement se fait sur une page sécurisée (Stripe). Au retour, une page confirme le paiement et ouvre le cours ; une notification vous le confirme aussi. Si vous annulez, rien n'est débité et vous pouvez recommencer plus tard.

En démonstration, la plateforme utilise un paiement de test : aucune carte réelle n'est débitée. Utilisez la carte **4242 4242 4242 4242**, une date future et n'importe quel code.

**Premium** : la page Premium indique la date du prochain renouvellement. **Arrêter le renouvellement** garde Premium actif jusqu'à la fin du mois payé ; vous pouvez le **reprendre** avant cette date. Une fois Premium terminé, les cours suivis grâce à lui se verrouillent : votre progression est conservée et revient si vous achetez le cours ou reprenez Premium. Les cours achetés restent à vous.

**Mes achats** liste vos paiements : cours achetés et mois de Premium, avec leur date et leur montant.

## Donner votre avis

Une fois une leçon terminée, vous pouvez noter le cours de 1 à 5 étoiles et ajouter un commentaire, en bas de sa page (section **Avis**). Vous pouvez modifier ou supprimer votre avis à tout moment. Sur la page, seuls votre prénom et l'initiale de votre nom apparaissent.

## Suivre les leçons

- Le programme reste affiché à gauche (bouton **Programme** sur téléphone) ; la leçon en cours est surlignée.
- **Vidéos** : utilisez la barre de lecture pour avancer ou revenir en arrière, le plein écran est disponible.
- **Documents** : les PDF s'affichent dans la page ; tous les documents peuvent être téléchargés.
- Passez à la leçon suivante avec le bouton en bas de page.

## Poser une question sur une leçon

Sous chaque leçon, l'onglet **Questions et réponses** réunit les questions des apprenants.

- **Poser une question** : un titre en une phrase, puis les détails (le code entre ``` est mis en forme).
- Le formateur est prévenu ; vous recevez une notification à chaque réponse, et la notification vous ramène à la question.
- Les réponses du formateur portent le badge **Formateur**. Vous pouvez aussi répondre aux autres apprenants.
- **J'ai la même question** fait remonter une question ; triez par **Les plus demandées** pour les voir en premier, ou cherchez dans les questions.
- L'auteur de la question (ou le formateur) peut **marquer une réponse comme solution** : la question apparaît alors comme résolue.
- Tout se met à jour en direct, sans recharger la page. Vous pouvez supprimer vos propres messages.

## Prendre des notes

L'onglet **Mes notes**, sous chaque leçon, garde vos notes personnelles : vous seul les voyez. Elles s'enregistrent toutes seules pendant que vous écrivez.

- Sur une vidéo, **Insérer le moment de la vidéo** ajoute le moment en cours, par exemple `[02:15]`. Chaque moment noté apparaît ensuite sous la note : un clic relance la vidéo à cet endroit.
- **Toutes mes notes de ce cours** les affiche dans l'ordre du programme, avec un lien vers chaque leçon.

## Passer un quiz

Les quiz apparaissent dans le programme, à la fin des modules. Ouvrez-en un pour voir ses règles : nombre de questions, durée, seuil de réussite et tentatives restantes.

- Cliquez sur **Commencer le quiz**. Si le quiz a une durée, un compte à rebours s'affiche en haut ; à la fin du temps, vos réponses sont envoyées automatiquement.
- Une question s'affiche à la fois. Les numéros en haut permettent de passer d'une question à l'autre ; ceux déjà répondus sont remplis.
- Pour un **choix multiple**, cochez toutes les bonnes réponses : la question ne rapporte des points que si vous cochez exactement les bonnes.
- Si vous rechargez la page, vos réponses sont conservées et la tentative reprend où vous en étiez.
- Cliquez sur **Terminer et envoyer**. Votre note s'affiche immédiatement, avec la correction et les explications du formateur (s'il les a activées).

Vous retrouvez toutes vos tentatives et leurs corrections sur la page du quiz.

## Le tuteur IA

Dans une leçon, le bouton **Tuteur IA**, en bas à droite, ouvre un assistant qui répond à vos questions sur le cours : une notion pas claire, un exemple, une reformulation, ou une question pour vérifier que vous avez compris.

- Il s'appuie sur le contenu du cours, en partant de la leçon ouverte. S'il utilise des connaissances qui ne sont pas dans le cours, il le précise.
- La réponse s'écrit au fur et à mesure. Votre conversation est conservée pour chaque cours ; l'icône de corbeille l'efface.
- Il ne donne pas les réponses des quiz, et il est indisponible pendant qu'un quiz est en cours.
- Ses réponses sont générées par une IA et peuvent contenir des erreurs : en cas de doute, fiez-vous au cours ou demandez au formateur.
- Le nombre de questions est limité (30 par heure par défaut).

Le bouton n'apparaît que si le tuteur est activé sur la plateforme.

## Votre progression

Chaque leçon terminée et chaque quiz réussi font avancer votre progression dans le cours.

- **Vidéos** : la leçon est marquée terminée automatiquement quand vous avez regardé presque toute la vidéo. Si vous vous arrêtez en cours de route, la vidéo reprendra au même endroit la prochaine fois.
- **Documents et textes** : cliquez sur **Marquer comme terminée** en bas de la leçon une fois lue. Vous pouvez annuler avec **Marquer comme non terminée**.
- **Quiz** : un quiz compte dès que vous l'avez réussi une fois.

Dans le programme, les leçons terminées et les quiz réussis sont marqués d'une coche jaune, et un module entièrement fait se remplit de jaune. À 100 %, le cours est terminé.

## Votre certificat

Quand un cours est terminé à 100 %, un certificat est délivré automatiquement et une notification vous prévient.

- Retrouvez-le dans **Mes certificats**, sur la page du cours ou dans **Mes cours**, et cliquez sur **Télécharger le certificat** pour obtenir le PDF.
- Il indique votre nom, la formation, le formateur, la date, votre score final aux quiz et un **code unique**.
- Pour prouver qu'il est authentique (à un employeur, par exemple), partagez le **lien de vérification** ou laissez scanner le **QR code** : il ouvre une page publique, accessible sans compte, qui confirme le certificat.
- **Ajouter à LinkedIn** ouvre votre profil LinkedIn avec la certification déjà remplie : nom de la formation, LearnHub comme émetteur, date, code et lien de vérification. **Partager** publie le lien de vérification dans votre fil.

## Votre tableau de bord

La page **Accueil** rassemble votre activité :

- **Reprendre là où vous vous êtes arrêté** : le dernier cours ouvert, sa progression et un bouton qui vous ramène à la bonne leçon ;
- les **classes virtuelles à venir** de vos cours : le formateur peut vous réunir en visioconférence. Vous recevez une notification quand une classe est programmée ; le bouton **Rejoindre** s'active 15 minutes avant le début et ouvre la salle dans un nouvel onglet ;
- vos chiffres : cours en cours et terminés, leçons terminées, temps d'apprentissage, score moyen aux quiz ;
- vos autres cours en cours, vos derniers résultats de quiz et vos certificats ;
- l'**activité récente** : vos notifications.

## Les notifications

La cloche en haut à droite indique le nombre de notifications non lues : note d'un quiz, cours terminé, certificat disponible, achat confirmé, réponse à votre question, annonce d'un formateur. Cliquez sur une notification pour aller à l'endroit concerné. Elles arrivent en direct, et celles reçues pendant votre absence vous attendent à la prochaine connexion. Ouvrez la cloche pour les lire ; **Tout marquer comme lu** remet le compteur à zéro.

## Mes cours

**Mes cours** liste vos inscriptions, la plus récemment ouverte en premier, avec votre progression. **Continuer** vous ramène directement à la dernière leçon ouverte.
