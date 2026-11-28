# Rapport d'utilisabilité et de retours

Projet 4 : plateforme de cours en ligne LearnHub.

Ce rapport rassemble :

1. une **évaluation de l'accessibilité** faite avec un outil automatique, sur toute l'interface ;
2. une **revue heuristique** de l'ergonomie, faite écran par écran ;
3. les **retours recueillis pendant le développement** et ce qui a été corrigé ;
4. le **protocole de test utilisateur**, avec le questionnaire SUS et les grilles de résultats.

Les parties 1 à 3 décrivent le travail déjà fait. La partie 4 est à mener avec de vrais participants : les grilles de la section 5 sont vides et ne doivent être remplies qu'avec les résultats observés.

---

## 1. Évaluation automatique de l'accessibilité

### Méthode

| | |
|---|---|
| Outil | axe-core 4.10, piloté par Playwright (Chromium) |
| Règles | WCAG 2.0 et 2.1, niveaux A et AA, plus les bonnes pratiques axe |
| Écrans | 22 écrans, tous rôles confondus (connexion, inscription, vérification publique, tableaux de bord apprenant/formateur/admin, catalogue, page de cours, leçon, quiz : accueil, passage, correction, mes cours, certificats, studio, éditeur de cours : programme, apprenants, informations, éditeur de quiz, résultats de quiz, administration : comptes, catégories) |
| Conditions | 2 largeurs (1280 px et 390 px, taille d'un téléphone) × 2 thèmes (clair et sombre), soit 88 analyses |
| Données | l'API est simulée avec des données réalistes, pour que chaque écran soit dans un état rempli (listes, graphiques, tableaux) |

Le script vérifie aussi qu'aucun écran ne défile horizontalement sur téléphone. Il est fourni dans [`tools/a11y-audit`](../tools/a11y-audit/README.md) pour refaire l'analyse.

### Résultats

Première analyse : **8 problèmes distincts** (A1 à A8) sur 12 écrans. Aucun écran ne défilait horizontalement.

| # | Problème | Gravité axe | Écrans | Correction |
|---|---|---|---|---|
| A1 | Contraste insuffisant (3,8:1) du texte de bas de page sur le panneau vert de connexion | grave | connexion, inscription | opacité du texte relevée : contraste supérieur à 4,5:1 |
| A2 | Texte vert foncé sur fond sombre (2,8:1) pour les leçons en aperçu gratuit, en thème sombre | grave | page de cours | couleur reprise du thème (vert clair en thème sombre) |
| A3 | `aria-label` « Non lue » sur un simple `div` : jamais lu par les lecteurs d'écran | grave | tableaux de bord | pastille masquée aux lecteurs d'écran, mot « Non lue » ajouté en texte masqué visuellement |
| A4 | Liste de définitions (`dl`) contenant un paragraphe : structure des chiffres clés invalide | grave | tableaux de bord formateur et admin | la ligne de détail devient un second `dd` |
| A5 | Tableau défilant non atteignable au clavier sur téléphone | grave | apprenants du cours, résultats de quiz | conteneur focalisable, avec rôle `region` et un nom |
| A6 | Colonnes d'actions sans en-tête | mineure | accueil du quiz, tableau de bord formateur | en-tête « Actions » masqué visuellement |
| A7 | Niveau de titre sauté (h1 puis h3) | modérée | catalogue, éditeur de cours | titres des cartes de cours et des modules passés en h2 |
| A8 | Page publique sans zone principale (`main`) | modérée | vérification de certificat | conteneur `main` ajouté |

Après correction : **0 problème** détecté sur les 88 analyses.

Un deuxième passage en thème sombre a révélé A2, absent en thème clair : les deux thèmes doivent être vérifiés à chaque modification des couleurs.

### Vérifications complémentaires, hors axe

axe ne détecte qu'une partie des problèmes d'accessibilité (de l'ordre de la moitié). Deux manques ont été trouvés en relisant l'interface au clavier :

| # | Problème | Correction |
|---|---|---|
| A9 | Pas de lien d'évitement : il fallait passer tout le menu et l'en-tête avant d'atteindre le contenu | lien « Aller au contenu principal », premier arrêt de tabulation sur chaque page connectée ; il place le focus sur le contenu (vérifié avec Playwright) |
| A10 | Indicateur de focus parfois peu visible (style par défaut du navigateur sur fond vert) | contour de 3 px dans la couleur principale du thème, contrasté en clair comme en sombre |

Points déjà en place, vérifiés à cette occasion :

- le programme d'un cours se réorganise au clavier (poignée, Espace, flèches, Espace) ;
- les graphiques ont un résumé textuel et un tableau des valeurs lisible par les lecteurs d'écran ;
- la progression, les résultats et la connexion temps réel sont annoncés (`aria-live`, libellés) ;
- les champs de formulaire ont tous une étiquette visible et les erreurs sont reliées au champ concerné.

**Limites.** Aucun test n'a été fait avec un lecteur d'écran réel (NVDA, VoiceOver) : c'est à prévoir avec les participants (section 4).

---

## 2. Revue heuristique

La revue reprend les 10 heuristiques de Nielsen. Elle a été faite par le développeur, donc sans le recul d'un évaluateur extérieur : elle sert à préparer les tests, pas à les remplacer.

| Heuristique | Ce que l'application fait | Limites relevées |
|---|---|---|
| **1. Visibilité de l'état du système** | barre de progression du cours dans la leçon, le programme, Mes cours et le tableau de bord ; compte à rebours du quiz ; indicateur de connexion temps réel ; tableaux de bord mis à jour en direct ; cloche avec nombre de non lues | |
| **2. Correspondance avec le monde réel** | vocabulaire du domaine (module, leçon, quiz, certificat) ; dates et durées au format français | |
| **3. Contrôle et liberté** | « Marquer comme non terminée » ; brouillon / publié réversible ; réponses du quiz conservées en cas de rechargement | un quiz envoyé ne peut pas être annulé (c'est voulu : la note est immédiate) |
| **4. Cohérence et standards** | un seul système de composants (MUI) ; la couleur safran est réservée à la progression et aux réussites, partout | |
| **5. Prévention des erreurs** | confirmation avant toute suppression ; questions de quiz verrouillées après les premières tentatives ; un admin ne peut ni modifier son propre compte ni retirer le dernier admin ; catégorie utilisée non supprimable | |
| **6. Reconnaître plutôt que se souvenir** | « Reprendre le cours » ramène à la dernière leçon ouverte ; boutons précédent / suivant qui suivent le programme, quiz compris | |
| **7. Flexibilité et efficacité** | filtres du catalogue (recherche, catégorie, niveau) ; glisser-déposer pour réorganiser le programme | pas de tri dans le catalogue ; pas de recherche dans l'onglet Apprenants (gênant au-delà de quelques dizaines d'inscrits) |
| **8. Design épuré** | une action principale par écran ; tableaux de bord limités à l'essentiel | |
| **9. Aide à la récupération après erreur** | messages d'erreur en français, liés au champ ; bouton « Réessayer » sur les erreurs de chargement ; pages 403 et 404 avec un chemin de retour | |
| **10. Aide et documentation** | guides apprenant, formateur et administrateur ; textes d'aide sur les écrans qui en ont besoin (correction des quiz, comptes désactivés) | pas d'aide contextuelle dans l'application elle-même |

### Fonctions absentes, à signaler aux participants

- pas de « mot de passe oublié » ni de page pour modifier son profil ou son mot de passe ;
- la relance des apprenants inactifs ouvre la messagerie de l'utilisateur (lien e-mail) : il n'y a pas de messagerie dans la plateforme ;
- l'interface n'existe qu'en français.

---

## 3. Retours recueillis pendant le développement

Chaque fonctionnalité a été installée et testée sur un poste Windows avec Docker Desktop. Les retours de ces essais ont été corrigés au fil de l'eau.

| # | Retour observé | Cause | Correction (commit) |
|---|---|---|---|
| R1 | Installation : la commande `cp` du README n'existe pas sous Windows | README écrit pour Linux et macOS | commandes Windows ajoutées au README (`copy`), avec la façon de vérifier que tout a démarré |
| R2 | Installation : l'image `minio/minio` ne se télécharge plus | image retirée de Docker Hub | image remplacée et création du bucket à la demande (`9f15fa7`) |
| R3 | Le backend restait « unhealthy » au premier démarrage | règle de sécurité mal construite, erreur au démarrage | règles sans méthode HTTP autorisées (`d3ee00b`) |
| R4 | « Je n'arrive pas à passer le quiz » depuis le programme d'un cours | les quiz n'étaient pas encore disponibles à cette étape | fonctionnalité quiz livrée (`68526da`, `809591e`) ; retour suivant : « ça marche » |
| R5 | À la fin des leçons d'un module, aucun bouton ne mène au quiz | les boutons précédent / suivant ne parcouraient que les leçons | navigation dans l'ordre du programme, quiz compris (`e42596b`) |
| R6 | « Le dashboard de l'apprenant » : l'accueil apprenant n'affichait presque rien | tableaux de bord encore prévus | tableaux de bord apprenant, formateur et admin (`c1aaf40`, `e06a29e`) |
| R7 | Certificat PDF : grand espace vide, couleurs et logo absents, ligne de vérification trop basse | première mise en page minimale | logo et couleurs LearnHub, résumé du programme, pied de page remonté (`1079f1f`) |

Ce qu'ils montrent :

- **R5** est le retour le plus utile : l'application fonctionnait, mais l'apprenant ne voyait pas la suite du parcours. Les tâches T3 et T4 du protocole (section 4) repassent par ce chemin.
- **R1 à R3** concernent l'installation. Pour un rendu de projet, c'est le premier contact de l'évaluateur avec l'application, d'où la procédure Windows détaillée dans le README.

---

## 4. Protocole de test utilisateur

Tout le matériel est prêt dans [`docs/tests-utilisateurs`](tests-utilisateurs/README.md) : le kit à imprimer (consentement, cartes des tâches, grilles d'observation, questionnaire SUS) et les fichiers vidéo et PDF de la tâche F2.

### Objectifs

- vérifier qu'un apprenant trouve un cours, le suit jusqu'au certificat et le fait vérifier, **sans aide** ;
- vérifier qu'un formateur crée un cours avec une vidéo, un document et un quiz, le publie et suit ses apprenants ;
- mesurer la satisfaction avec le questionnaire SUS.

### Participants

5 à 8 personnes par profil, ce qui suffit à faire ressortir la plupart des problèmes d'un parcours :

- **apprenants** : étudiants, avec ou sans habitude des plateformes de cours ;
- **formateurs** : enseignants ou étudiants avancés qui ont déjà préparé un support de cours.

Au moins un participant devrait utiliser un lecteur d'écran ou naviguer uniquement au clavier.

### Déroulement d'une séance (30 à 40 minutes)

1. **Accueil (3 min)** : expliquer que c'est l'application qui est testée, pas la personne, et demander l'accord pour prendre des notes (et enregistrer l'écran le cas échéant).
2. **Tâches (20 à 25 min)** : lire chaque tâche à voix haute, puis laisser faire. Demander de penser à voix haute. Ne pas aider ; au bout de 3 minutes de blocage, noter un échec et passer à la suite.
3. **Questionnaire SUS (3 min)**.
4. **Entretien (5 min)** : qu'est-ce qui vous a plu, gêné, manqué ?

Avant chaque séance : base réinitialisée (`docker compose down -v` puis `docker compose up -d`), comptes de démonstration du README.

### Tâches apprenant

| # | Tâche lue au participant | Réussite si |
|---|---|---|
| T1 | Créez-vous un compte apprenant. | arrive sur son tableau de bord |
| T2 | Trouvez un cours de développement web pour débutant et inscrivez-vous. | inscrit, première leçon ouverte |
| T3 | Suivez la première leçon, puis passez à la suivante. | leçon marquée terminée, leçon suivante ouverte |
| T4 | Passez le quiz du premier module. | quiz envoyé, note lue |
| T5 | Fermez l'onglet, revenez sur LearnHub et reprenez là où vous étiez. | utilise « Reprendre le cours » ou retrouve la leçon en moins d'une minute |
| T6 | Terminez le cours et téléchargez votre certificat. | PDF ouvert |
| T7 | Montrez comment un employeur peut vérifier ce certificat. | ouvre le lien de vérification ou scanne le QR code |

### Tâches formateur

| # | Tâche lue au participant | Réussite si |
|---|---|---|
| F1 | Créez un cours « Initiation à Git » avec un module « Les bases ». | cours et module créés |
| F2 | Ajoutez une leçon vidéo et une leçon PDF avec les fichiers fournis (`lecon-git-init.mp4`, `commandes-git.pdf`). | deux leçons avec leur fichier |
| F3 | Mettez la leçon PDF avant la vidéo. | ordre changé |
| F4 | Ajoutez le quiz décrit sur la carte des tâches (deux questions, dont une à plusieurs bonnes réponses), avec un seuil de réussite de 70 %. | quiz enregistré, sans erreur restante |
| F5 | Publiez le cours. | statut « Publié » |
| F6 | (après qu'un apprenant a suivi le cours) Dites-moi qui n'a pas terminé et quelle question du quiz a été la plus ratée. | répond juste, avec l'onglet Apprenants et les résultats du quiz |

### Mesures

- **taux de réussite** par tâche (réussie, réussie avec difficulté, échouée) ;
- **temps** par tâche ;
- **erreurs** : clics hors du chemin attendu, retours en arrière ;
- **score SUS** (0 à 100). La moyenne habituelle est autour de 68 ; au-dessus de 80, l'utilisabilité est jugée bonne.

### Questionnaire SUS

Réponse de 1 (pas du tout d'accord) à 5 (tout à fait d'accord) :

1. Je pense que j'aimerais utiliser LearnHub régulièrement.
2. J'ai trouvé LearnHub inutilement complexe.
3. J'ai trouvé LearnHub facile à utiliser.
4. Je pense que j'aurais besoin de l'aide d'une personne technique pour utiliser LearnHub.
5. J'ai trouvé que les différentes fonctions de LearnHub étaient bien intégrées.
6. J'ai trouvé qu'il y avait trop d'incohérences dans LearnHub.
7. J'imagine que la plupart des gens apprendraient très vite à utiliser LearnHub.
8. J'ai trouvé LearnHub très lourd à utiliser.
9. Je me suis senti(e) en confiance en utilisant LearnHub.
10. J'ai dû apprendre beaucoup de choses avant de pouvoir utiliser LearnHub.

Calcul : pour les questions impaires, réponse − 1 ; pour les paires, 5 − réponse ; la somme est multipliée par 2,5.

---

## 5. Résultats des tests utilisateurs

À remplir après les séances, avec les seuls résultats observés.

### Participants

| Code | Profil | Habitude des plateformes de cours | Date |
|---|---|---|---|
| P1 | | | |
| P2 | | | |
| P3 | | | |
| P4 | | | |
| P5 | | | |

### Réussite des tâches

R = réussie, D = réussie avec difficulté, E = échouée, avec le temps.

| Tâche | P1 | P2 | P3 | P4 | P5 | Réussite |
|---|---|---|---|---|---|---|
| T1 | | | | | | |
| T2 | | | | | | |
| T3 | | | | | | |
| T4 | | | | | | |
| T5 | | | | | | |
| T6 | | | | | | |
| T7 | | | | | | |

(même tableau pour F1 à F6)

### Scores SUS

| Participant | Score |
|---|---|
| P1 | |
| P2 | |
| P3 | |
| P4 | |
| P5 | |
| **Moyenne** | |

### Problèmes observés

Gravité : 1 = gêne légère, 2 = ralentit nettement, 3 = bloque la tâche.

| # | Problème | Tâche | Participants concernés | Gravité | Correction proposée | Statut |
|---|---|---|---|---|---|---|
| | | | | | | |

### Citations marquantes

-

### Conclusion

À rédiger : ce qui fonctionne, les trois problèmes à corriger en priorité, et ce qui a été corrigé après les tests.
