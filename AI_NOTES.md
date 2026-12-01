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

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| | | |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi :
- Trouvés par moi, pas par l'IA :
- Règles supposées par l'IA, absentes de la spécification :

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| | |

## MED-204 - Quality gate de mutation

- Score mesuré :
- Seuil choisi, et pourquoi :
- Score de la Pull Request de preuve :

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
