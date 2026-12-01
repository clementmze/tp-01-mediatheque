# Notes du TP 1

## MED-101 - Faire tourner le projet

Environnement : Windows 11, JDK 21 Temurin (21.0.13.1), lundi 30/11/2026.

- **Trouvé** : `test` lance 17 tests unitaires : `ServiceEmpruntTest` (9), `CalculateurPenalitesTest` (5), `GrilleTarifaireTest` (2), `LettreRelanceTest` (1). Résultat : 14 verts, 3 rouges, `BUILD FAILURE`. Les rouges sont tous dans `ServiceEmpruntTest` (livre, BD, DVD) : la date calculée a un jour de plus que la date attendue (mardi au lieu de lundi). `verify` s'arrête sur les mêmes échecs, sans construire le jar.
- **Tests d'intégration** : `verify -DskipUTs` donne `Tests run: 3, Failures: 0, Errors: 0, Skipped: 3` et `BUILD SUCCESS` : `EmpruntRepositoryJdbcIT` (2) et `ScenarioQuotaIT` (1). Ils sont ignorés car `@EnabledIfEnvironmentVariable` exige `MEDIATHEQUE_DB_URL`, absente du poste. Vérifié avec un PostgreSQL 17 temporaire dans Docker et les 3 variables définies : `Skipped: 0`, les 3 passent.
- **Changé** : rien dans le code. JDK 21 installé, car le poste n'avait qu'un JDK 25.
- **Surprise** : un build peut être vert sans qu'aucun test d'intégration n'ait été exécuté.

## MED-102 - Une CI à chaque push et à chaque PR

- **Trouvé** : sur Linux, une erreur de plus que sous Windows : `GrilleTarifaireTest` échoue avec `Configuration introuvable dans le classpath : /penalites.properties`. Le code demande `penalites.properties`, mais le fichier s'appelle `Penalites.properties` depuis le commit `b5f492b` (23/06/2026). Windows ne distingue pas les majuscules dans les noms de fichiers, Linux si.
- **Changé** : création de `.github/workflows/ci.yml` (job `tests-unitaires`, Ubuntu, Java 21 Temurin, `./mvnw -B test`). Fichier renommé en `penalites.properties` par deux `git mv`, car Git sous Windows ne voit pas un simple changement de casse. Aucun test modifié.
- **Pourquoi personne ne l'a vu** : toute l'équipe travaille sous Windows, sans CI. Le jar, lui, échoue aussi sous Windows : dans une archive, les noms sont sensibles à la casse.
- **Reste rouge** : les 3 tests du lundi dans `ServiceEmpruntTest`, traités dans MED-103.

## MED-103 - « Les tests étaient rouges lundi »

- **Trouvé** : les 3 tests échouent le lundi **et le dimanche**. Les durées (21, 14, 7 jours) sont des multiples de 7 : le retour tombe le même jour de la semaine que l'emprunt. Le service reporte au mardi, mais le test attendait `LocalDate.now()` + la durée, sans report. Le code avait raison, les tests avaient tort.
- **Changé** : `ServiceEmprunt` reçoit une `Clock` (l'ancien constructeur garde l'horloge réelle). Les tests utilisent une horloge figée au jeudi 26/11/2026 et des dates écrites en dur. Nouveau test : un livre emprunté le lundi 23/11/2026 est à rendre le mardi 15/12/2026.
- **Preuve** : sur les 7 jours de la semaine simulés, 18 tests verts chaque jour (avant : 3 rouges le lundi et le dimanche). Sans le report au mardi dans `emprunter()`, le nouveau test échoue.

| Livre emprunté le | Date calculée par le service | Date attendue par l'ancien test | Résultat |
|---|---|---|---|
| jeudi 26/11/2026 | jeudi 17/12/2026 | jeudi 17/12/2026 | vert |
| lundi 23/11/2026 | mardi 15/12/2026 | lundi 14/12/2026 | rouge |

## MED-104 - Les tests d'intégration en CI

- **Trouvé** : les tests `*IT` ne tournaient jamais en CI, qui ne lançait que `test`. De plus, sans `MEDIATHEQUE_DB_URL`, Maven les ignore et reste vert : `Tests run: 3, Skipped: 3`, `BUILD SUCCESS`.
- **Changé** : job `tests-integration` dans `ci.yml`, lancé après `tests-unitaires` (`needs`). PostgreSQL 17 démarre en *service container* avec un *health check*. `./mvnw -B verify -DskipUTs` évite de relancer les tests unitaires.
- **Garde-fou** : une étape lit `failsafe-summary.xml` et fait échouer le job si un test d'intégration est ignoré ou si aucun n'a tourné. Vérifié sous Linux : vert avec la base (`Skipped: 0`), rouge si on retire `MEDIATHEQUE_DB_URL` ou les classes `*IT`.
- **Pourquoi un vrai PostgreSQL** : c'est la base de production. Une base en mémoire peut accepter du SQL que PostgreSQL refuse, ou l'inverse, et donc donner un faux vert.

## MED-105 - Quality gate sécurité et protection de `main`

- **Trouvé** : Trivy signale CVE-2022-42889 (« Text4Shell », CRITICAL) dans `commons-text` 1.9, corrigée en 1.10.0.
- **Est-on exposé ?** Non. La faille passe par l'interpolateur par défaut (`StringSubstitutor.createInterpolator()`), qui évalue `${script:...}`, `${dns:...}` ou `${url:...}`. `LettreRelance` utilise `new StringSubstitutor(map)`, qui ne remplace que les clés de la map. Vérifié avec la version 1.9 : un titre `${java:version}` reste tel quel dans la lettre, alors que l'interpolateur l'évalue.
- **Pourquoi corriger quand même** : une autre utilisation de la bibliothèque pourrait nous exposer demain. Ignorer la CVE masquerait ce risque, alors que la montée de version ne coûte qu'une ligne.
- **Changé** : job `securite` (Trivy, HIGH et CRITICAL, action épinglée par SHA) et `commons-text` 1.9 → 1.15.0. Après : 0 vulnérabilité, 18 tests verts. La montée corrige aussi CVE-2025-48924 (MEDIUM) dans `commons-lang3`, dépendance transitive.
- **Protection de `main`** : ruleset `protection-main` : Pull Request obligatoire, checks `tests-unitaires`, `tests-integration` et `securite` requis, suppression et force-push interdits, aucun contournement possible (administrateur compris).
- **Preuve** : la [PR n° 7](https://github.com/clementmze/tp-01-mediatheque/pull/7), avec un test volontairement cassé, ne peut pas être fusionnée :

![La PR n° 7 ne peut pas être fusionnée](docs/med-105-merge-bloque.png)

## MED-106 (bonus) - Une CI rapide, sous Ubuntu et Windows

- **Changé** : matrice `ubuntu-latest` / `windows-latest` pour les tests unitaires, `fail-fast: false`, `cache: maven` dans les deux jobs Java, `shell: bash` pour lancer la même commande sur les deux systèmes. Ruleset adapté : la matrice renomme le check en `tests-unitaires (ubuntu-latest)` et `tests-unitaires (windows-latest)`.
- **Résultat** : les étapes de test sont bien plus rapides, mais la durée totale ne baisse pas, car `tests-integration` attend maintenant aussi Windows, plus lent.
- **Débrief** : une CI uniquement sous Windows n'aurait pas détecté MED-102, car Windows ignore la casse des noms de fichiers.

| | Avant | Après, cache vide | Après, cache rempli |
|---|---|---|---|
| Tests unitaires (Ubuntu) | 10 à 14 s | 12 s | 4 s |
| Tests unitaires (Windows) | - | 15 s | 11 s |
| Tests d'intégration | 12 à 16 s | 14 s | 5 s |
| Pipeline complète | 56 à 57 s | 71 s | 58 s |
