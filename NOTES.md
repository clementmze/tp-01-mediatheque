# Notes du TP 1

## MED-101 - Faire tourner le projet

Environnement : Windows 11, JDK 21 Temurin (21.0.13.1), lundi 30/11/2026.

- **Trouvé** : `test` lance 17 tests unitaires : `ServiceEmpruntTest` (9), `CalculateurPenalitesTest` (5), `GrilleTarifaireTest` (2), `LettreRelanceTest` (1). Résultat : 14 verts, 3 rouges, `BUILD FAILURE`. Les rouges sont tous dans `ServiceEmpruntTest` (livre, BD, DVD) : la date calculée a un jour de plus que la date attendue (mardi au lieu de lundi). `verify` s'arrête sur les mêmes échecs, sans construire le jar.
- **Tests d'intégration** : `verify -DskipUTs` donne `Tests run: 3, Failures: 0, Errors: 0, Skipped: 3` et `BUILD SUCCESS` : `EmpruntRepositoryJdbcIT` (2) et `ScenarioQuotaIT` (1). Ils sont ignorés car `@EnabledIfEnvironmentVariable` exige `MEDIATHEQUE_DB_URL`, absente du poste. Vérifié avec un PostgreSQL 17 temporaire dans Docker et les 3 variables définies : `Skipped: 0`, les 3 passent.
- **Changé** : rien dans le code. JDK 21 installé, car le poste n'avait qu'un JDK 25.
- **Surprise** : un build peut être vert sans qu'aucun test d'intégration n'ait été exécuté.
