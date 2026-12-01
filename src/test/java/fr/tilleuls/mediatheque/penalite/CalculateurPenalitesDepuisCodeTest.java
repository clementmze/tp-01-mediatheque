package fr.tilleuls.mediatheque.penalite;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculateurPenalitesDepuisCodeTest {

    private static final LocalDate DATE_EMPRUNT = LocalDate.of(2024, 3, 1);
    private static final LocalDate DATE_RETOUR_PREVUE = LocalDate.of(2024, 3, 15);
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    // --- Catégorie d'adhérent ---

    @Test
    void un_enfant_ne_paie_aucune_penalite_meme_tres_en_retard() {
        assertEquals(ZERO, calculer(3, Categorie.ENFANT, TypeDocument.DVD, 365));
    }

    @Test
    void un_adulte_paie_la_meme_penalite_qu_un_etudiant() {
        assertEquals(
                calculer(3, Categorie.ETUDIANT, TypeDocument.LIVRE, 10),
                calculer(3, Categorie.ADULTE, TypeDocument.LIVRE, 10));
    }

    // --- Tolérance ---

    @Test
    void aucune_penalite_pour_un_retour_en_avance() {
        assertEquals(ZERO, calculer(3, Categorie.ADULTE, TypeDocument.LIVRE, -5));
    }

    @Test
    void aucune_penalite_pour_un_retour_a_la_date_prevue_avec_tolerance() {
        assertEquals(ZERO, calculer(3, Categorie.ADULTE, TypeDocument.LIVRE, 0));
    }

    @Test
    void aucune_penalite_quand_le_retard_est_egal_a_la_tolerance() {
        assertEquals(ZERO, calculer(3, Categorie.ADULTE, TypeDocument.LIVRE, 3));
    }

    @Test
    void sans_tolerance_aucune_penalite_la_veille_de_la_date_prevue() {
        assertEquals(ZERO, calculer(0, Categorie.ADULTE, TypeDocument.LIVRE, -1));
    }

    // --- Plafond ---

    @Test
    void la_penalite_juste_au_dessus_du_plafond_est_plafonnee() {
        assertEquals(new BigDecimal("10.00"), calculer(3, Categorie.ADULTE, TypeDocument.DVD, 24));
    }

    @Test
    void la_penalite_reste_plafonnee_pour_un_tres_long_retard() {
        assertEquals(new BigDecimal("10.00"), calculer(3, Categorie.ADULTE, TypeDocument.DVD, 1000));
    }

    @Test
    void le_plafond_est_rendu_avec_deux_decimales() {
        GrilleTarifaire grille = grille("0.10", "10", 3);
        assertEquals(new BigDecimal("10.00"), calculer(grille, 1000));
    }

    // --- Outils ---

    private static BigDecimal calculer(int tolerance, Categorie categorie, TypeDocument type, int joursApresDatePrevue) {
        GrilleTarifaire grille = new GrilleTarifaire(
                Map.of(
                        TypeDocument.LIVRE, new BigDecimal("0.10"),
                        TypeDocument.BD, new BigDecimal("0.15"),
                        TypeDocument.DVD, new BigDecimal("0.50")),
                new BigDecimal("10.00"),
                tolerance);
        return new CalculateurPenalites(grille)
                .calculer(emprunt(categorie, type, DATE_RETOUR_PREVUE), DATE_RETOUR_PREVUE.plusDays(joursApresDatePrevue));
    }

    private static BigDecimal calculer(GrilleTarifaire grille, int joursApresDatePrevue) {
        return new CalculateurPenalites(grille).calculer(
                emprunt(Categorie.ADULTE, TypeDocument.LIVRE, DATE_RETOUR_PREVUE),
                DATE_RETOUR_PREVUE.plusDays(joursApresDatePrevue));
    }

    private static GrilleTarifaire grille(String tarif, String plafond, int tolerance) {
        BigDecimal tarifUnique = new BigDecimal(tarif);
        return new GrilleTarifaire(
                Map.of(
                        TypeDocument.LIVRE, tarifUnique,
                        TypeDocument.BD, tarifUnique,
                        TypeDocument.DVD, tarifUnique),
                new BigDecimal(plafond),
                tolerance);
    }

    private static Emprunt emprunt(Categorie categorie, TypeDocument type, LocalDate dateRetourPrevue) {
        LocalDate dateEmprunt = dateRetourPrevue.equals(DATE_RETOUR_PREVUE)
                ? DATE_EMPRUNT
                : dateRetourPrevue.minusDays(14);
        return new Emprunt(
                new Adherent("A001", "Camille Durand", categorie),
                new Document("D001", "Un titre", type),
                dateEmprunt,
                dateRetourPrevue);
    }
}
