package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.model.Reservation;

import java.util.ArrayList;
import java.util.List;

/**
 * Implémentation en mémoire, utilisée par les tests et la démo.
 */
public class ReservationRepositoryEnMemoire implements ReservationRepository {

    private final List<Reservation> reservations = new ArrayList<>();

    @Override
    public void enregistrer(Reservation reservation) {
        reservations.add(reservation);
    }

    @Override
    public List<Reservation> duDocument(String codeDocument) {
        return reservations.stream()
                .filter(reservation -> reservation.document().code().equals(codeDocument))
                .toList();
    }

    @Override
    public List<Reservation> deLAdherent(String numeroAdherent) {
        return reservations.stream()
                .filter(reservation -> reservation.adherent().numero().equals(numeroAdherent))
                .toList();
    }

    @Override
    public List<Reservation> toutes() {
        return List.copyOf(reservations);
    }
}
