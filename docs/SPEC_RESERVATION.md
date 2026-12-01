# Réservations - spécification v1

Rédigée par Nadia Benali, responsable de l'accueil. Pour toute question sur ces
règles, c'est elle qu'il faut voir.

## Pourquoi

Aujourd'hui, quand un adhérent cherche un document déjà emprunté, on lui dit de
repasser. Il repasse, le document est reparti, il est mécontent. On veut qu'il
puisse le réserver, et qu'on le lui mette de côté quand il revient.

## US 1 - Réserver un document

*En tant qu'adhérent, je veux réserver un document emprunté, pour qu'on me le
garde quand il sera rendu.*

- **R1.** On ne peut réserver qu'un document **actuellement emprunté**. Un document
  disponible en rayon ne se réserve pas : l'adhérent l'emprunte directement.
- **R2.** Un adhérent ne peut pas réserver deux fois le même document s'il a déjà
  une réservation en cours dessus.
- **R3.** Un adhérent peut avoir au maximum **3 réservations en cours**
  (**1** pour un enfant).
- **R4.** Une réservation acceptée est **en attente**. Les réservations d'un même
  document sont servies dans l'ordre où elles ont été faites.

Une réservation refusée l'est avec un message qui explique pourquoi, que l'accueil
peut lire à l'adhérent.

## US 2 - Mettre le document de côté quand il est rendu

*En tant qu'agent d'accueil, quand on me rend un document réservé, je veux savoir à
qui le mettre de côté.*

- **R5.** Quand le document est rendu, la **plus ancienne** réservation en attente
  sur ce document devient **disponible**.
- **R6.** L'adhérent a jusqu'à la **date limite de retrait** pour venir le chercher :
  le jour du retour **+ 3 jours**. Si cette date tombe un jour de fermeture
  (dimanche ou lundi), elle est reportée au mardi suivant.
- **R7.** S'il n'y a aucune réservation en attente, il ne se passe rien : le
  document retourne en rayon.

## US 3 - Libérer les documents qui n'ont pas été retirés

*En tant qu'agent d'accueil, chaque matin, je veux libérer les documents qui n'ont
pas été retirés à temps.*

- **R8.** Une réservation disponible reste valable jusqu'à sa date limite de retrait
  **incluse**. Le lendemain, elle **expire**.
- **R9.** Quand une réservation expire, la réservation en attente suivante sur le même
  document devient disponible. Sa date limite est calculée à partir du jour de
  l'expiration, avec la même règle (+ 3 jours, report au mardi).

## Un exemple complet

1. Le livre *Les Misérables* est emprunté par Mme Dupont.
2. M. Petit le réserve le mardi 10/11, puis Mme Leroy le jeudi 12/11. Les deux
   réservations sont en attente.
3. Mme Dupont le rend le jeudi 19/11. La réservation de M. Petit devient disponible.
   Date limite : 19/11 + 3 jours = dimanche 22/11, reportée au mardi 24/11.
4. M. Petit ne vient pas. Le mercredi 25/11 au matin, sa réservation expire. Celle de
   Mme Leroy devient disponible jusqu'au samedi 28/11.

## Hors périmètre de la v1

- Le retrait du document : l'accueil fait un emprunt classique.
- L'annulation d'une réservation par l'adhérent.
- Les notifications (e-mail, SMS).
