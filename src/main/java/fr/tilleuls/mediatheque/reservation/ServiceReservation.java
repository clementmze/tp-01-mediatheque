package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepository;
import fr.tilleuls.mediatheque.emprunt.ServiceEmprunt;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Réservations de documents. Règles métier : docs/SPEC_RESERVATION.md
 */
public class ServiceReservation {

    private static final int MAXIMUM = 3;
    private static final int MAXIMUM_ENFANT = 1;
    private static final int JOURS_POUR_RETIRER = 3;

    private final ReservationRepository reservations;
    private final EmpruntRepository emprunts;
    private final Clock horloge;

    public ServiceReservation(ReservationRepository reservations, EmpruntRepository emprunts, Clock horloge) {
        this.reservations = reservations;
        this.emprunts = emprunts;
        this.horloge = horloge;
    }

    /**
     * US 1 : un adhérent réserve un document.
     *
     * @throws ReservationRefuseeException si la réservation n'est pas possible
     */
    public Reservation reserver(Adherent adherent, Document document) {
        if (!emprunts.estEmprunte(document.code())) {
            throw new ReservationRefuseeException("« " + document.titre()
                    + " » n'est pas emprunté actuellement : il ne peut pas être réservé");
        }
        List<Reservation> enCours = reservations.deLAdherent(adherent.numero()).stream()
                .filter(ServiceReservation::estEnCours)
                .toList();
        if (enCours.stream().anyMatch(reservation -> reservation.document().code().equals(document.code()))) {
            throw new ReservationRefuseeException("Vous avez déjà une réservation en cours sur « "
                    + document.titre() + " »");
        }
        int maximum = adherent.categorie() == Categorie.ENFANT ? MAXIMUM_ENFANT : MAXIMUM;
        if (enCours.size() >= maximum) {
            throw new ReservationRefuseeException("Nombre maximum de réservations en cours atteint ("
                    + maximum + ")");
        }

        Reservation reservation = new Reservation(adherent, document, LocalDate.now(horloge));
        reservations.enregistrer(reservation);
        return reservation;
    }

    /**
     * US 2 : le document vient d'être rendu à l'accueil.
     *
     * @return la réservation mise à disposition, ou vide si personne n'attendait ce document
     */
    public Optional<Reservation> documentRendu(Document document) {
        return mettreDeCotePourLeSuivant(document);
    }

    /**
     * US 3 : traitement lancé chaque matin par l'accueil.
     *
     * @return les réservations qui viennent d'expirer
     */
    public List<Reservation> expirerReservations() {
        LocalDate aujourdhui = LocalDate.now(horloge);
        List<Reservation> expirees = reservations.toutes().stream()
                .filter(reservation -> reservation.statut() == StatutReservation.DISPONIBLE)
                .filter(reservation -> reservation.dateLimiteRetrait().isBefore(aujourdhui))
                .toList();
        for (Reservation reservation : expirees) {
            reservation.expirer();
            mettreDeCotePourLeSuivant(reservation.document());
        }
        return expirees;
    }

    private Optional<Reservation> mettreDeCotePourLeSuivant(Document document) {
        Optional<Reservation> suivante = reservations.duDocument(document.code()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .findFirst();
        LocalDate dateLimite = ServiceEmprunt.premierJourDOuverture(
                LocalDate.now(horloge).plusDays(JOURS_POUR_RETIRER));
        suivante.ifPresent(reservation -> reservation.mettreADisposition(dateLimite));
        return suivante;
    }

    /**
     * Hypothèse en attente de validation par Nadia : une réservation disponible est en cours.
     */
    private static boolean estEnCours(Reservation reservation) {
        return reservation.statut() != StatutReservation.EXPIREE;
    }
}
