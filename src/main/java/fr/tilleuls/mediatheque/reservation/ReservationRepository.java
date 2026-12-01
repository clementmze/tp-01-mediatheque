package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.model.Reservation;

import java.util.List;

public interface ReservationRepository {

    void enregistrer(Reservation reservation);

    /** Les réservations d'un document, tous statuts confondus, dans l'ordre où elles ont été faites. */
    List<Reservation> duDocument(String codeDocument);

    /** Les réservations d'un adhérent, tous statuts confondus. */
    List<Reservation> deLAdherent(String numeroAdherent);

    /** Toutes les réservations, dans l'ordre où elles ont été faites. */
    List<Reservation> toutes();
}
