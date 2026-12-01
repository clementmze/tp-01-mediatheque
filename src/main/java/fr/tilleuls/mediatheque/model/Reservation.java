package fr.tilleuls.mediatheque.model;

import java.time.LocalDate;

public class Reservation {

    private final Adherent adherent;
    private final Document document;
    private final LocalDate dateReservation;
    private StatutReservation statut = StatutReservation.EN_ATTENTE;
    private LocalDate dateLimiteRetrait;

    public Reservation(Adherent adherent, Document document, LocalDate dateReservation) {
        this.adherent = adherent;
        this.document = document;
        this.dateReservation = dateReservation;
    }

    public void mettreADisposition(LocalDate dateLimiteRetrait) {
        this.statut = StatutReservation.DISPONIBLE;
        this.dateLimiteRetrait = dateLimiteRetrait;
    }

    public void expirer() {
        this.statut = StatutReservation.EXPIREE;
    }

    public Adherent adherent() {
        return adherent;
    }

    public Document document() {
        return document;
    }

    public LocalDate dateReservation() {
        return dateReservation;
    }

    public StatutReservation statut() {
        return statut;
    }

    /**
     * Date jusqu'à laquelle l'adhérent peut venir chercher le document.
     * Vide tant que la réservation n'est pas disponible.
     */
    public LocalDate dateLimiteRetrait() {
        return dateLimiteRetrait;
    }
}
