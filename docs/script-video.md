# Script de la vidéo de démonstration

Vidéo `learnhub-demo.mp4` : 1 min 54, 1920×1080, sous-titres incrustés, sans son. Le texte ci-dessous est la voix off à lire (ou à enregistrer puis ajouter à la vidéo). Il est un peu plus détaillé que les sous-titres ; lu posément, chaque passage tient dans sa scène.

Pour ajouter la voix enregistrée (`voix.m4a`) à la vidéo sans la réencoder :

```
ffmpeg -i learnhub-demo.mp4 -i voix.m4a -map 0:v -map 1:a -c:v copy -c:a aac -shortest learnhub-demo-voix.mp4
```

| Temps | Scène | Voix off |
|---|---|---|
| 0:00 – 0:05 | LearnHub | Voici LearnHub, une plateforme de cours en ligne développée pour le projet 4. |
| 0:05 – 0:12 | Accueil | Sans créer de compte, un visiteur découvre les formations, les prix, le fonctionnement de la plateforme et les questions fréquentes. |
| 0:12 – 0:22 | Catalogue | Le catalogue se recherche, se filtre par catégorie, niveau et prix, et se trie. Les filtres restent dans l’adresse : on peut partager une recherche. |
| 0:22 – 0:30 | Page d’un cours | Chaque cours présente ce qu’on va apprendre, son programme avec des aperçus gratuits, son formateur et les avis des apprenants. |
| 0:30 – 0:40 | Exercice de code | Sous une leçon, l’apprenant peut faire un exercice JavaScript. Il écrit son code, lance les tests, et voit le résultat de chacun. Le code s’exécute dans le navigateur, isolé dans un Web Worker et arrêté après trois secondes : une boucle infinie ne bloque rien. Quand tous les tests passent, la leçon est validée. |
| 0:40 – 0:49 | Questions et réponses | Chaque leçon a ses questions et réponses. Le formateur est notifié en direct par WebSocket, et la réponse apparaît chez l’apprenant sans recharger la page. |
| 0:49 – 0:58 | Révision par IA | L’onglet Révision : l’IA lit la leçon et en tire un résumé, les points à retenir et des fiches question-réponse. Elles sont créées une fois et partagées par tous les apprenants. |
| 0:58 – 1:06 | Statistiques d’abandon | Côté formateur, les statistiques montrent leçon par leçon combien d’apprenants arrivent, terminent et s’arrêtent. La plateforme signale l’étape où l’on perd le plus de monde. |
| 1:06 – 1:15 | Quiz en classe | En classe, le formateur projette un quiz en direct. Les participants scannent le QR code et rejoignent avec un simple pseudo, sans compte. |
| 1:15 – 1:22 | Quiz en classe | Le compteur de réponses avance en direct. À l’affichage, chaque téléphone indique si la réponse est juste, et la classe voit la répartition. Volontairement, il n’y a ni points ni classement. |
| 1:22 – 1:30 | Paiement et factures | Les cours payants s’achètent à l’unité ou avec l’abonnement Premium, par Stripe en mode test. Chaque achat a sa facture PDF, avec la TVA. |
| 1:30 – 1:37 | Trois langues | L’interface existe en français, en anglais et en arabe. En arabe, toute la mise en page se lit de droite à gauche. |
| 1:37 – 1:46 | Administration | L’administratrice suit l’ensemble de la plateforme : chiffre d’affaires, inscriptions, questions sans réponse, et elle modère les avis. |
| 1:46 – 1:53 | Conclusion | LearnHub couvre tout le parcours : découvrir, apprendre, être aidé, évalué et certifié. Spring Boot avec JAX-RS, JPA et PostgreSQL, WebSocket, PDFBox et React, le tout lancé par Docker Compose, avec 76 tests automatiques. |

Les écrans viennent de l'application réelle, avec des données de démonstration.
