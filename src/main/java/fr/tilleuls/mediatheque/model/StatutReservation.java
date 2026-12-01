package fr.tilleuls.mediatheque.model;

public enum StatutReservation {
    /** Le document n'est pas encore revenu, ou d'autres adhérents sont avant dans la file. */
    EN_ATTENTE,
    /** Le document est mis de côté à l'accueil, l'adhérent peut venir le chercher. */
    DISPONIBLE,
    /** L'adhérent n'est pas venu chercher le document à temps. */
    EXPIREE
}
