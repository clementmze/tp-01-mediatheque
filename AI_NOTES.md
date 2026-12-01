# AI_NOTES

Nom :
Outil(s) d'IA utilisé(s) : Copilot / ChatGPT / autre : Claude Code

Pour chaque ticket, notez les prompts importants, ce que vous avez gardé, ce que vous
avez rejeté ou modifié, et pourquoi. Quelques lignes suffisent : on cherche vos
décisions, pas un roman.

## MED-201 - La pénalité de Mme Lefèvre

Outil : Claude Code. Deux agents neufs, un par étape, qui n'ont reçu que le prompt et n'ont utilisé aucun outil (aucun fichier lu).

**Étape 1 (tests à partir du code)**
- Prompt : « Écris des tests JUnit 5 pour cette classe Java », avec le code complet de `CalculateurPenalites.java`, et la signature des autres types pour que les tests compilent.
- Résultat des tests : 29 tests, **29 verts**. Le bug n'est pas vu. Un test annonçait même en commentaire « comportement actuel du code, à confirmer avec la règle métier ».

**Étape 2 (tests à partir de la spécification)**
- Prompt : « Écris des tests JUnit 5 pour une classe dont voici la spécification et la signature publique. Tu n'as pas accès à son code », avec la section « Pénalités de retard » de `PROJET.md`, le constructeur et `calculer`, et la signature des autres types.
- Résultat des tests : 36 tests, **19 rouges**. Par exemple, pour un livre avec 3 jours de retard : attendu 0, obtenu 0,20 €.

**Étape 3 (correction)**
- Test ajouté dans `CalculateurPenalitesTest` : le cas de Mme Lefèvre (A-1187, prévu le 13/10/2026, rendu le 16/10/2026). Rouge avant (0,20 € au lieu de 0,00 €), vert après.
- Cause : `joursDeRetard` ajoutait 1 (« jour du retour inclus ») depuis le refactor `db60844` du 03/07/2026. Tout retard comptait un jour de trop.
- Correction : `+ 1` retiré et javadoc corrigée. Aucun test qui existait avant ce ticket n'a été supprimé ni modifié.

**Pourquoi les tests de l'étape 1 étaient verts :** l'IA n'avait que le code, donc elle y a pris ses valeurs attendues. Elle a lu le `+ 1` et la javadoc comme une règle métier. Ces tests vérifient que le code fait ce qu'il fait, pas qu'il fait ce qu'il doit faire : ils ont figé le bug.

**Pourquoi le test existant ne voyait rien :** `un_retard_au_dela_de_la_tolerance_est_facture` vérifie seulement que le montant est positif, donc 0,60 € ou 0,80 € lui conviennent autant l'un que l'autre.

**Gardé, modifié, rejeté**
- Étape 2 : les 36 tests sont gardés tels quels.
- Étape 1 : après la correction, 20 tests sur 29 sont devenus rouges.
  - 16 rejetés : leur valeur attendue venait du bug. Les règles correspondantes sont déjà testées à l'étape 2, et 7 d'entre eux testaient une méthode interne (`joursDeRetard`).
  - 4 retirés en attendant la réponse de Nadia (arrondi) : la spécification n'en dit rien, l'IA a pris la règle dans le code.
  - 2 corrigés alors qu'ils restaient **verts par hasard** : leur nom annonçait un cas limite (3 jours de retard, juste au-dessus du plafond) qui n'était plus celui testé.
  - 7 gardés tels quels.

**Question à Nadia, réponse attendue**

| Question posée | Réponse de Nadia |
|---|---|
| Faut-il arrondir une pénalité au centime, et dans quel sens ? Le code arrondit au plus proche, le demi-centime vers le haut. Avec les tarifs actuels (0,20 € et 0,50 €), le cas ne se présente pas. | |

**Qualité des tests générés (grille du module 2)**

| Critère | Étape 1 (code) | Étape 2 (spécification) |
|---|---|---|
| Pertinence | Faible : 20 sur 29 reprennent le calcul du code, bug compris | Bonne : 36 sur 36 correspondent à la règle |
| Exécutabilité | Compilent et s'exécutent sans retouche | Compilent et s'exécutent sans retouche |
| Reproductibilité | Dates fixes, aucun appel à l'horloge | Dates fixes, aucun appel à l'horloge |
| Couverture | Limites testées, mais décalées d'un jour | Tolérance, plafond, catégories, types et calendrier |
| Faux positifs | 20 échecs à tort après la correction | 0 |

L'étape 1 a surtout produit des faux négatifs : le bug était présent et aucun test ne l'a signalé.

## MED-202 - Mesurer la force des tests

| | Avant | Après |
|---|---|---|
| Couverture de lignes | 74 % (90/122) | 74 % (90/122) |
| Score de mutation | 71 % (35/49) | 73 % (36/49) |
| Score sur `emprunt` | 93 % (14/15) | 100 % (15/15) |
| Score sur `penalite` | 95 % (18/19) | 95 % (18/19) |

Les 12 mutants sans couverture sont tous dans les classes de réservation (MED-203). La couverture de lignes n'a pas bougé alors qu'un mutant de plus est tué : elle ne mesure pas la force des tests.

Avant MED-201, `penalite` avait déjà 93 % de couverture de lignes, et PIT montrait un survivant sur la ligne du bug : remplacer le `+ 1` de `joursDeRetard` par `- 1` ne faisait échouer aucun test.

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| `EmpruntRepositoryEnMemoire`, l. 29 | `replaced boolean return with true` | Tué par `les_emprunts_d_un_autre_adherent_ne_comptent_pas_dans_le_quota`. Le filtre laissait passer tous les emprunts, et aucun test n'avait plusieurs adhérents face au quota. |
| `CalculateurPenalites`, l. 29 | `changed conditional boundary` (`<=` devient `<`) | Équivalent avec toute grille que l'application peut charger. Seule la valeur 0 distingue les deux versions, et tarif x 0 donne aussi 0,00 €. Voir ci-dessous. |

**Tests proposés par l'IA, modifiés ou rejetés**

Prompt : « Pour chacun, propose une méthode de test JUnit 5 qui le tue », avec la ligne, la description du mutant et le code autour (agent neuf, aucun fichier lu).

- **Rejeté** (mutant `<=`) : l'IA propose une grille sans tarif DVD. Le test tue bien le mutant (vérifié avec PIT : 100 % sur `penalite`), car la version mutée cherche un tarif absent et lève une exception. Mais `GrilleTarifaire.charger()` refuse une grille incomplète : le test fige un détail d'implémentation pour un cas impossible en production. On préfère garder ce survivant, expliqué.
- **Modifié** (mutant du filtre) : l'IA appelait directement `repository.nombreEmpruntsEnCours`. Le mutant était tué (vérifié), mais le test ne disait rien du métier. Version retenue : un adhérent a 5 emprunts, un autre adhérent doit quand même pouvoir emprunter.

## MED-203 - Les réservations

**Cas listés avant la génération des tests**

Cette liste n'a pas été faite sans IA : elle a été écrite avec Claude Code à partir de la spécification, avant de faire générer les tests par un agent neuf.

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| R1 | Document emprunté : réservation acceptée | nominal |
| R1 | Document disponible en rayon : refus avec message | erreur |
| R1 | Document rendu et mis de côté pour un autre adhérent | limite, spec muette |
| R1 | L'emprunteur réserve le document qu'il a lui-même emprunté | limite, spec muette |
| R2 | Deuxième réservation du même document, la première en attente : refus | erreur |
| R2 | Deuxième réservation du même document, la première disponible | limite, spec muette |
| R2 | Nouvelle réservation après expiration de la première : acceptée | limite |
| R2 | Deux adhérents différents réservent le même document : acceptées | nominal |
| R3 | Adulte : 3 acceptées, la 4e refusée | limite |
| R3 | Étudiant : 3 acceptées, la 4e refusée | limite |
| R3 | Enfant : 1 acceptée, la 2e refusée | limite |
| R3 | Une réservation expirée ne compte plus | limite |
| R3 | Une réservation disponible compte-t-elle dans le maximum ? | limite, spec muette |
| R3 | Les réservations d'un autre adhérent ne comptent pas | nominal |
| R4 | Réservation acceptée : en attente, datée du jour, sans date limite | nominal |
| R4 | Plusieurs réservations : servies dans l'ordre | nominal |
| R5 | Document rendu : la plus ancienne en attente devient disponible, les autres attendent | nominal |
| R5 | Une réservation expirée, plus ancienne, est ignorée | limite |
| R5 | Les réservations d'un autre document ne bougent pas | limite |
| R5 | Document rendu alors qu'une réservation est déjà disponible dessus | limite, spec muette |
| R6 | Date limite = retour + 3 jours | nominal |
| R6 | + 3 jours tombe un dimanche, puis un lundi : mardi | limite |
| R6 | + 3 jours tombe un samedi : pas de report | limite |
| R7 | Aucune réservation : rien ne se passe | nominal |
| R7 | Seulement des réservations expirées : rien ne se passe | limite |
| R8 | Le jour de la date limite : toujours disponible | limite |
| R8 | Le lendemain : expirée | limite |
| R8 | Une réservation en attente n'expire jamais | limite |
| R9 | À l'expiration, la suivante devient disponible, + 3 jours à partir de l'expiration | nominal |
| R9 | Même calcul avec report au mardi | limite |
| R9 | Expiration sans personne derrière | limite |
| R9 | Plusieurs documents expirent le même matin | limite |
| R9 | Traitement du matin lancé avec plusieurs jours de retard : quel est le jour de l'expiration ? | limite, spec muette |
| R9 | Réservation retirée par un emprunt classique : elle reste disponible, puis expire ? | limite, spec muette |
| R1 à R9 | Exemple complet de la spécification | nominal |

**Tests générés (étape 2)**

Prompt : « Écris les tests JUnit 5 de `ServiceReservation`, à partir de la spécification et du squelette ci-dessous (les méthodes ne sont pas encore implémentées) », avec la spécification, les signatures du squelette et la consigne de citer la règle dans chaque nom (agent neuf, aucun fichier lu). Résultat : 51 tests. Avant l'implémentation, les 47 actifs étaient rouges ; après, ils sont verts. Aucun test n'a été modifié pour passer au vert.

**Comparaison avec la liste ci-dessus**
- Trouvés par l'IA, pas dans la liste : emprunt d'un autre document (R1), refus sans enregistrement (R1 à R3), un message différent par motif de refus, changement d'année (R6), réservation expirée non renvoyée une seconde fois (R8), traitement relancé le même jour (R9).
- Dans la liste, pas trouvés par l'IA : l'emprunteur réserve son propre document (R1), un document mis de côté pour un autre adhérent (R1), une réservation retirée par un emprunt classique (R8, R9).
- Règles supposées par l'IA, absentes de la spécification :
  - une réservation disponible compte comme « en cours » (R2 et R3, 3 tests), non signalé ;
  - rendre un document déjà mis de côté ne change rien (R7, 1 test), non signalé ;
  - le cas d'un traitement lancé en retard (R9) : signalé, et non testé.

Les 4 tests fondés sur une supposition sont gardés mais désactivés (`@Disabled`) jusqu'à la réponse de Nadia. Avec le code actuel, ils seraient verts.

**PIT** : 31 mutants sur 31 tués dans `reservation`, aucun survivant. Score total : 99 % (72/73), couverture de lignes 97 % (155/160). Le seul survivant est celui de MED-202.

**Qualité des tests générés (grille du module 2)**

| Critère | Résultat |
|---|---|
| Pertinence | 47 tests conformes à la spécification, 4 fondés sur une supposition |
| Exécutabilité | Compilent et s'exécutent sans retouche |
| Reproductibilité | Horloge réglée par le test, aucune date du jour |
| Couverture | R1 à R9 et l'exemple complet ; il manque 3 cas de la liste |
| Faux positifs | 0 |

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| R1 : l'emprunteur peut-il réserver le document qu'il a lui-même emprunté ? Pour l'instant, oui : la règle ne dit pas qui peut réserver. | |
| R2, R3 : une réservation disponible (mise de côté) est-elle « en cours » ? Pour l'instant, oui. | |
| R5, R7 : que faire si on rend un document déjà mis de côté ? Pour l'instant, la plus ancienne réservation en attente devient disponible, sinon rien. | |
| R8, R9 : une réservation retirée par un emprunt classique reste disponible, puis expire, et le suivant est servi alors que le document est sorti. Que faut-il faire ? Pour l'instant, rien : le retrait est hors périmètre. | |
| R9 : date limite un samedi, médiathèque fermée dimanche et lundi, traitement lancé le mardi. Le « jour de l'expiration » est-il le dimanche ou le mardi ? Pour l'instant, le jour où le traitement est lancé. | |

## MED-204 - Quality gate de mutation

- Score mesuré :
- Seuil choisi, et pourquoi :
- Score de la Pull Request de preuve :

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
