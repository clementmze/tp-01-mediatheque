# TP 2 - L'IA écrit les tests, vous en êtes responsables

**Durée** : un après-midi (environ 3 h 30)
**Socle obligatoire** : tickets MED-201 à MED-204 · **Bonus** : MED-205

## Le contexte

Deuxième semaine de mission à la médiathèque **Les Tilleuls**. La CI que vous avez
mise en place au TP 1 tourne sur `main` : tests unitaires sous Ubuntu et Windows,
tests d'intégration contre PostgreSQL, analyse Trivy. Les règles métier sont dans
[PROJET.md](PROJET.md).

Deux nouveautés depuis la semaine dernière :

- l'accueil a ouvert un ticket sur une pénalité facturée à tort ;
- Nadia Benali, responsable de l'accueil, a écrit la spécification d'une nouvelle
  fonctionnalité : les **réservations** ([docs/SPEC_RESERVATION.md](docs/SPEC_RESERVATION.md)).
  Inès a préparé le squelette du code.

Le chef de projet vous a laissé ce message :

> L'équipe a maintenant Copilot et ChatGPT. Utilisez-les, on va plus vite. Mais je
> veux pouvoir faire confiance aux tests, qu'ils soient écrits par vous ou par une IA.

### L'IA dans ce TP

L'IA n'est pas seulement autorisée : elle est **demandée**. Copilot (dans votre IDE)
ou ChatGPT, au choix.

Vous restez responsable de chaque test qui entre dans le dépôt. Tout ce que l'IA
vous propose, vous le notez dans [AI_NOTES.md](AI_NOTES.md) : le prompt, ce que vous
avez gardé, ce que vous avez rejeté, et pourquoi. C'est ce fichier qui sera regardé
au débrief.

### Comment lire un ticket

Chaque ticket donne un **objectif** et des **critères d'acceptation**. Si vous bloquez
plus de 10 minutes, ouvrez les indices, un par un.

## Avant de commencer (10 min)

Même environnement qu'au TP 1 : JDK 21 et Git, ou GitHub Codespaces.

1. **Forkez** ce dépôt, clonez **votre fork**, et activez les workflows dans l'onglet
   **Actions** de votre fork.
2. Vérifiez que tout est vert :

   **Windows (PowerShell)**

   ```powershell
   .\mvnw.cmd test
   ```

   **Linux, macOS, Git Bash, Codespaces**

   ```bash
   ./mvnw test
   ```

3. Vérifiez votre accès à l'IA : Copilot dans VS Code ou IntelliJ (l'offre gratuite
   suffit pour MED-201 à MED-204), ou ChatGPT dans le navigateur.
4. Une branche par ticket, une Pull Request vers le `main` **de votre fork**.

## MED-201 - « Elle a payé une pénalité qu'elle ne devait pas » · 30 min

Ticket ouvert par l'accueil :

> Mme Martine Lefèvre (adhérente adulte, carte A-1187) a emprunté *Le Petit Prince*
> (livre). Retour prévu le **mardi 13/10/2026**, rendu le **vendredi 16/10/2026** :
> 3 jours de retard, donc dans la tolérance. Elle a été facturée **0,20 €**.

Les tests de `CalculateurPenalites` sont tous verts. L'équipe propose de « demander
à l'IA d'écrire plus de tests ». Vous allez essayer, de deux façons.

**Étape 1 : des tests à partir du code.** Ouvrez une nouvelle conversation avec l'IA.
Donnez-lui **uniquement** le code de `CalculateurPenalites.java`, et demandez-lui des
tests JUnit 5. Ajoutez-les au projet et lancez-les. Notez le résultat.

**Étape 2 : des tests à partir de la spécification.** Ouvrez une **nouvelle**
conversation. Donnez-lui **uniquement** la section « Pénalités de retard » de
`PROJET.md`, et la signature publique de la classe (le constructeur et `calculer`).
Demandez-lui des tests JUnit 5. Ajoutez-les et lancez-les. Notez le résultat.

**Étape 3 : comprendre et corriger.**

**Critères d'acceptation**
- Un test reproduit exactement le cas de Mme Lefèvre. Il est rouge avant la
  correction et vert après.
- Le bug est corrigé dans le code. Aucun test existant n'a été supprimé.
- Dans `AI_NOTES.md`, vous expliquez pourquoi les tests de l'étape 1 étaient verts.

<details>
<summary>Indice 1</summary>

Pour écrire un test, il faut une **valeur attendue**. Dans l'étape 1, où l'IA
a-t-elle trouvé ses valeurs attendues ? Lisez la javadoc de `joursDeRetard`.
</details>

<details>
<summary>Indice 2</summary>

Relisez le test existant `un_retard_au_dela_de_la_tolerance_est_facture`. Que
vérifie-t-il **vraiment** ?
</details>

**Question pour le débrief** : quand on demande à une IA de tester un code, qu'est-ce
qu'elle teste vraiment ?

## MED-202 - Mesurer la force des tests · 35 min

« Les tests sont bons : 93 % de couverture sur les pénalités. » La couverture dit quelles
lignes ont été **exécutées** par les tests. Elle ne dit pas si les tests auraient
**remarqué** une erreur sur ces lignes.

**Le test de mutation** répond à cette question. L'outil **PIT** modifie votre code,
une petite modification à la fois : un `<=` devient `<`, un `+` devient `-`, un
`return x` devient `return null`… Chaque version modifiée s'appelle un **mutant**.
Pour chaque mutant, PIT relance les tests :

- au moins un test échoue : le mutant est **tué**, vos tests ont vu l'erreur ;
- tous les tests passent : le mutant a **survécu**, vos tests n'ont rien vu.

**Objectif** : mesurer la force des tests existants, puis la renforcer avec l'aide de
l'IA.

**Étape 1 : installer PIT.** Ajoutez ce plugin dans la section `<plugins>` du
`pom.xml` :

```xml
<plugin>
    <groupId>org.pitest</groupId>
    <artifactId>pitest-maven</artifactId>
    <version>1.30.2</version>
    <dependencies>
        <dependency>
            <groupId>org.pitest</groupId>
            <artifactId>pitest-junit5-plugin</artifactId>
            <version>1.2.3</version>
        </dependency>
    </dependencies>
    <configuration>
        <targetClasses>
            <param>fr.tilleuls.mediatheque.*</param>
        </targetClasses>
        <excludedClasses>
            <param>fr.tilleuls.mediatheque.emprunt.EmpruntRepositoryJdbc</param>
        </excludedClasses>
        <excludedTestClasses>
            <param>*IT</param>
        </excludedTestClasses>
        <timestampedReports>false</timestampedReports>
    </configuration>
</plugin>
```

**Étape 2 : lancer PIT et lire le rapport.**

**Windows (PowerShell)**

```powershell
.\mvnw.cmd test-compile org.pitest:pitest-maven:mutationCoverage
```

**Linux, macOS, Git Bash, Codespaces**

```bash
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
```

Ouvrez `target/pit-reports/index.html` dans un navigateur. Cliquez sur une classe :
les lignes en rouge portent des mutants survivants.

Les classes de réservation apparaissent en *no coverage* : c'est normal, elles
seront traitées dans MED-203.

**Étape 3 : tuer les mutants survivants.** Pour chacun, demandez à l'IA un test qui
le tue, en lui donnant la ligne et la description du mutant. Relisez ce qu'elle
propose avant de l'ajouter.

**Critères d'acceptation**
- Dans `AI_NOTES.md` : la couverture de lignes et le score de mutation, **avant** et
  **après** vos nouveaux tests.
- Chaque mutant survivant dans les paquets `emprunt` et `penalite` est soit tué par
  un nouveau test, soit expliqué : pourquoi aucun test ne peut le tuer.
- Au moins un test proposé par l'IA a été modifié ou rejeté, et vous expliquez
  pourquoi.

<details>
<summary>Indice 1</summary>

« *changed conditional boundary* » : PIT a remplacé un `<=` par un `<` (ou
l'inverse). Cherchez la valeur pour laquelle les deux versions donnent un résultat
différent. Et si cette valeur n'existe pas ?
</details>

<details>
<summary>Indice 2</summary>

« *replaced boolean return with true* » dans un filtre : le filtre laisse tout
passer. Vos tests mettent-ils en jeu **plusieurs** adhérents ?
</details>

**Question pour le débrief** : 93 % de couverture de lignes sur les pénalités, et un
bug qui facturait les adhérents à tort. Que mesurait vraiment la couverture ?

## MED-203 - Les réservations, en TDD avec l'IA · 60 min

**Objectif** : implémenter les réservations décrites dans
[docs/SPEC_RESERVATION.md](docs/SPEC_RESERVATION.md) (US 1 à 3), en écrivant les
tests **avant** le code.

Inès a préparé le squelette : `Reservation`, `StatutReservation`, le dépôt en mémoire,
et `ServiceReservation`, dont les méthodes sont vides.

**Étape 1 : lister les cas, sans IA (10 min).** Lisez la spécification. Dans
`AI_NOTES.md`, listez les cas à tester : une ligne par cas, la règle concernée (R1 à
R9), et son type (nominal, limite ou erreur).

**Étape 2 : faire générer les tests.** Donnez à l'IA la spécification et les classes
du squelette. Demandez-lui les tests JUnit 5 de `ServiceReservation`. Comparez avec
votre liste :

- les cas que l'IA a trouvés et pas vous ;
- les cas que vous avez trouvés et pas l'IA ;
- les règles que l'IA a **supposées**, alors que la spécification ne dit rien.

**Étape 3 : implémenter.** Lancez les tests : ils doivent être rouges. Implémentez
`ServiceReservation` jusqu'à ce qu'ils soient verts. Ne modifiez pas un test pour le
faire passer. Si un test est faux par rapport à la spécification, corrigez-le, et
notez-le.

> **La spécification n'est pas parfaite.** Quand vous, ou l'IA, devez supposer
> quelque chose qu'elle ne dit pas, ne tranchez pas seuls : demandez à Nadia. Pendant
> le TP, Nadia, c'est votre formateur.

**Critères d'acceptation**
- Chaque règle de R1 à R9 a au moins un test, dont le nom ou un commentaire cite la
  règle.
- L'exemple complet de la spécification est un test.
- Tous les tests sont verts, en local et dans la CI.
- PIT ne laisse aucun mutant survivant dans le paquet `reservation`, ou chaque
  survivant est expliqué dans `AI_NOTES.md`.
- Chaque décision qui ne vient pas de la spécification a été validée par Nadia, et
  notée dans `AI_NOTES.md`.

<details>
<summary>Indice 1</summary>

`ServiceReservation` reçoit une `Clock`, comme `ServiceEmprunt` depuis le TP 1. Dans
un test qui se déroule sur plusieurs jours, créez un service par jour, avec une
horloge figée sur ce jour, et les mêmes dépôts.
</details>

<details>
<summary>Indice 2 (à n'ouvrir qu'après l'étape 2)</summary>

Relisez R1 mot à mot : **qui** peut réserver un document emprunté ?
</details>

<details>
<summary>Indice 3 (à n'ouvrir qu'après l'étape 2)</summary>

R2 et R3 parlent de réservations « en cours ». Une réservation **disponible**,
c'est-à-dire mise de côté à l'accueil, est-elle en cours ? La spécification le
dit-elle ?
</details>

**Question pour le débrief** : combien de règles l'IA a-t-elle inventées sans le
signaler ?

## MED-204 - Une quality gate sur la force des tests · 25 min

**Objectif** : la CI refuse une Pull Request qui affaiblit les tests.

**Critères d'acceptation**
- Un job `mutation`, qui ne démarre que si `tests-unitaires` est vert, lance PIT.
- Le job échoue si le score de mutation passe sous un **seuil** que vous avez
  choisi. Vous justifiez ce seuil dans `AI_NOTES.md` : ni 0, ni 100.
- Le rapport HTML de PIT est téléchargeable depuis le run, **même quand le job
  échoue**.
- La preuve : une Pull Request qui supprime tous les `assertEquals` de
  `ServiceReservationTest` est rouge. Fermez-la ensuite sans la merger.

<details>
<summary>Indice 1</summary>

PIT a une option `mutationThreshold`. Mesurez votre score, puis essayez la Pull
Request de preuve : quel score obtient-elle ?
</details>

<details>
<summary>Indice 2</summary>

L'action `actions/upload-artifact` publie des fichiers avec le run. Pour qu'un step
s'exécute même après l'échec d'un step précédent : `if: ${{ !cancelled() }}`.
</details>

**Question pour le débrief** : pourquoi ne pas exiger 100 % ?

## MED-205 (bonus) - Copilot relit vos Pull Requests · 30 min

**Prérequis** : la revue de code par Copilot est incluse dans Copilot Student
(gratuit via [GitHub Education](https://education.github.com)), pas dans l'offre
gratuite. Sans elle, faites le même exercice en collant le diff de la Pull Request
dans Copilot Chat ou ChatGPT.

**Objectif** : mesurer ce qu'une revue par IA apporte, et où elle s'arrête.

1. Dans **Settings → Rules → Rulesets** de votre fork, créez une règle sur `main`
   avec *Automatically request Copilot code review*.
2. Ouvrez une Pull Request qui ajoute un test volontairement faible, par exemple un
   test de réservation qui ne vérifie qu'un `assertNotNull`. Copilot le signale-t-il ?
3. Ajoutez un fichier `.github/copilot-instructions.md` qui décrit ce que vous
   attendez d'une revue de tests sur ce projet. Ouvrez une nouvelle Pull Request du
   même genre et comparez.
4. Redemandez une revue sur la même Pull Request. Obtenez-vous les mêmes remarques ?

**Critères d'acceptation**
- Dans `AI_NOTES.md` : ce que Copilot a trouvé et manqué, avec et sans le fichier
  d'instructions.
- Votre position, argumentée : une approbation de Copilot doit-elle compter pour
  autoriser un merge sur `main` ?

**Question pour le débrief** : au TP 1, on a rendu la pipeline déterministe. Une revue
par IA l'est-elle ? Quelle place lui donner dans la CI ?

## Ce que vous rendez

- Le lien vers votre fork, avec le workflow final sur `main`.
- Le fichier `AI_NOTES.md` complété.
