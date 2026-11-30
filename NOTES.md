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
