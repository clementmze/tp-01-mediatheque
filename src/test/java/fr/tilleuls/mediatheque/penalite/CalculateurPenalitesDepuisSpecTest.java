package fr.tilleuls.mediatheque.penalite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CalculateurPenalitesDepuisSpecTest {

    private static final LocalDate DATE_EMPRUNT = LocalDate.of(2025, 3, 3);
    private static final LocalDate DATE_RETOUR_PREVUE = LocalDate.of(2025, 3, 24);

    private CalculateurPenalites calculateur;

    @BeforeEach
    void preparer_le_calculateur() {
        GrilleTarifaire grille = new GrilleTarifaire(
                Map.of(
                        TypeDocument.LIVRE, new BigDecimal("0.20"),
                        TypeDocument.BD, new BigDecimal("0.20"),
                        TypeDocument.DVD, new BigDecimal("0.50")),
                new BigDecimal("5.00"),
                3);
        calculateur = new CalculateurPenalites(grille);
    }

    // --- Sans retard ---

    @Test
    void aucune_penalite_pour_un_retour_en_avance() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.LIVRE, -5);
    }

    @Test
    void aucune_penalite_pour_un_retour_tres_en_avance() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.DVD, -20);
    }

    @Test
    void aucune_penalite_pour_un_retour_le_jour_prevu() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.LIVRE, 0);
    }

    // --- Tolerance ---

    @Test
    void aucune_penalite_pour_un_jour_de_retard() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.LIVRE, 1);
    }

    @Test
    void aucune_penalite_pour_deux_jours_de_retard() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.LIVRE, 2);
    }

    @Test
    void aucune_penalite_pour_un_livre_rendu_avec_exactement_trois_jours_de_retard() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.LIVRE, 3);
    }

    @Test
    void aucune_penalite_pour_une_bd_rendue_avec_exactement_trois_jours_de_retard() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.BD, 3);
    }

    @Test
    void aucune_penalite_pour_un_dvd_rendu_avec_exactement_trois_jours_de_retard() {
        verifier_penalite("0", Categorie.ADULTE, TypeDocument.DVD, 3);
    }

    // --- Jours factures au-dela de la tolerance ---

    @Test
    void un_seul_jour_facture_pour_un_livre_rendu_avec_quatre_jours_de_retard() {
        verifier_penalite("0.20", Categorie.ADULTE, TypeDocument.LIVRE, 4);
    }

    @Test
    void un_seul_jour_facture_pour_une_bd_rendue_avec_quatre_jours_de_retard() {
        verifier_penalite("0.20", Categorie.ADULTE, TypeDocument.BD, 4);
    }

    @Test
    void un_seul_jour_facture_pour_un_dvd_rendu_avec_quatre_jours_de_retard() {
        verifier_penalite("0.50", Categorie.ADULTE, TypeDocument.DVD, 4);
    }

    @Test
    void deux_jours_factures_pour_un_livre_rendu_avec_cinq_jours_de_retard() {
        verifier_penalite("0.40", Categorie.ADULTE, TypeDocument.LIVRE, 5);
    }

    @Test
    void deux_jours_factures_pour_une_bd_rendue_avec_cinq_jours_de_retard() {
        verifier_penalite("0.40", Categorie.ADULTE, TypeDocument.BD, 5);
    }

    @Test
    void deux_jours_factures_pour_un_dvd_rendu_avec_cinq_jours_de_retard() {
        verifier_penalite("1.00", Categorie.ADULTE, TypeDocument.DVD, 5);
    }

    @Test
    void sept_jours_factures_pour_un_livre_rendu_avec_dix_jours_de_retard() {
        verifier_penalite("1.40", Categorie.ADULTE, TypeDocument.LIVRE, 10);
    }

    // --- Categories ---

    @Test
    void un_etudiant_paie_le_meme_montant_qu_un_adulte() {
        verifier_penalite("0.40", Categorie.ETUDIANT, TypeDocument.LIVRE, 5);
    }

    @Test
    void un_etudiant_beneficie_de_la_tolerance() {
        verifier_penalite("0", Categorie.ETUDIANT, TypeDocument.DVD, 3);
    }

    @Test
    void un_etudiant_beneficie_du_plafond() {
        verifier_penalite("5.00", Categorie.ETUDIANT, TypeDocument.DVD, 60);
    }

    @Test
    void un_enfant_ne_paie_pas_juste_au_dela_de_la_tolerance() {
        verifier_penalite("0", Categorie.ENFANT, TypeDocument.LIVRE, 4);
    }

    @Test
    void un_enfant_ne_paie_jamais_quel_que_soit_le_type_de_document() {
        for (TypeDocument type : TypeDocument.values()) {
            verifier_penalite("0", Categorie.ENFANT, type, 10);
        }
    }

    @Test
    void un_enfant_ne_paie_pas_meme_avec_un_retard_depassant_le_plafond() {
        for (TypeDocument type : TypeDocument.values()) {
            verifier_penalite("0", Categorie.ENFANT, type, 365);
        }
    }

    // --- Plafond ---

    @Test
    void montant_non_plafonne_pour_un_livre_juste_sous_le_plafond() {
        verifier_penalite("4.80", Categorie.ADULTE, TypeDocument.LIVRE, 27);
    }

    @Test
    void montant_egal_au_plafond_pour_un_livre_rendu_avec_vingt_huit_jours_de_retard() {
        verifier_penalite("5.00", Categorie.ADULTE, TypeDocument.LIVRE, 28);
    }

    @Test
    void montant_plafonne_pour_un_livre_des_le_premier_depassement() {
        verifier_penalite("5.00", Categorie.ADULTE, TypeDocument.LIVRE, 29);
    }

    @Test
    void montant_non_plafonne_pour_une_bd_juste_sous_le_plafond() {
        verifier_penalite("4.80", Categorie.ADULTE, TypeDocument.BD, 27);
    }

    @Test
    void montant_plafonne_pour_une_bd_des_le_premier_depassement() {
        verifier_penalite("5.00", Categorie.ADULTE, TypeDocument.BD, 29);
    }

    @Test
    void montant_non_plafonne_pour_un_dvd_juste_sous_le_plafond() {
        verifier_penalite("4.50", Categorie.ADULTE, TypeDocument.DVD, 12);
    }

    @Test
    void montant_egal_au_plafond_pour_un_dvd_rendu_avec_treize_jours_de_retard() {
        verifier_penalite("5.00", Categorie.ADULTE, TypeDocument.DVD, 13);
    }

    @Test
    void montant_plafonne_pour_un_dvd_des_le_premier_depassement() {
        verifier_penalite("5.00", Categorie.ADULTE, TypeDocument.DVD, 14);
    }

    @Test
    void montant_plafonne_pour_un_retard_d_un_an() {
        for (TypeDocument type : TypeDocument.values()) {
            verifier_penalite("5.00", Categorie.ADULTE, type, 365);
        }
    }

    @Test
    void le_plafond_s_applique_a_chaque_emprunt_separement() {
        Emprunt premier = emprunt(Categorie.ADULTE, TypeDocument.DVD);
        Emprunt second = new Emprunt(
                premier.adherent(),
                new Document("D-002", "Autre document", TypeDocument.DVD),
                DATE_EMPRUNT,
                DATE_RETOUR_PREVUE);
        LocalDate dateRetour = DATE_RETOUR_PREVUE.plusDays(60);

        verifier_montant("5.00", calculateur.calculer(premier, dateRetour), "premier emprunt");
        verifier_montant("5.00", calculateur.calculer(second, dateRetour), "second emprunt");
    }

    // --- Calendrier ---

    @Test
    void le_retard_se_calcule_a_cheval_sur_deux_mois() {
        verifier_penalite_entre("0.40", LocalDate.of(2025, 4, 28), LocalDate.of(2025, 5, 3));
    }

    @Test
    void le_retard_se_calcule_a_cheval_sur_deux_annees() {
        verifier_penalite_entre("0.40", LocalDate.of(2024, 12, 29), LocalDate.of(2025, 1, 3));
    }

    @Test
    void le_retard_compte_le_29_fevrier_d_une_annee_bissextile() {
        verifier_penalite_entre("0.40", LocalDate.of(2024, 2, 27), LocalDate.of(2024, 3, 3));
    }

    @Test
    void le_retard_depasse_un_mois_complet() {
        verifier_penalite_entre("5.00", LocalDate.of(2025, 3, 24), LocalDate.of(2025, 4, 25));
    }

    // --- Grille tarifaire ---

    @Test
    void le_tarif_la_tolerance_et_le_plafond_proviennent_de_la_grille() {
        GrilleTarifaire autreGrille = new GrilleTarifaire(
                Map.of(
                        TypeDocument.LIVRE, new BigDecimal("0.30"),
                        TypeDocument.BD, new BigDecimal("0.40"),
                        TypeDocument.DVD, new BigDecimal("1.00")),
                new BigDecimal("2.00"),
                1);
        CalculateurPenalites autreCalculateur = new CalculateurPenalites(autreGrille);

        verifier_montant("0",
                autreCalculateur.calculer(
                        emprunt(Categorie.ADULTE, TypeDocument.LIVRE), DATE_RETOUR_PREVUE.plusDays(1)),
                "tolerance de la grille");
        verifier_montant("0.30",
                autreCalculateur.calculer(
                        emprunt(Categorie.ADULTE, TypeDocument.LIVRE), DATE_RETOUR_PREVUE.plusDays(2)),
                "tarif livre de la grille");
        verifier_montant("0.40",
                autreCalculateur.calculer(
                        emprunt(Categorie.ADULTE, TypeDocument.BD), DATE_RETOUR_PREVUE.plusDays(2)),
                "tarif BD de la grille");
        verifier_montant("2.00",
                autreCalculateur.calculer(
                        emprunt(Categorie.ADULTE, TypeDocument.DVD), DATE_RETOUR_PREVUE.plusDays(10)),
                "plafond de la grille");
    }

    // --- Outils ---

    private void verifier_penalite(
            String attendu, Categorie categorie, TypeDocument type, int joursDeRetard) {
        BigDecimal montant = calculateur.calculer(
                emprunt(categorie, type), DATE_RETOUR_PREVUE.plusDays(joursDeRetard));
        verifier_montant(attendu, montant, categorie + ", " + type + ", " + joursDeRetard + " jour(s)");
    }

    private void verifier_penalite_entre(
            String attendu, LocalDate dateRetourPrevue, LocalDate dateRetour) {
        Emprunt emprunt = new Emprunt(
                new Adherent("A-001", "Camille Martin", Categorie.ADULTE),
                new Document("D-001", "Document de test", TypeDocument.LIVRE),
                dateRetourPrevue.minusDays(21),
                dateRetourPrevue);
        verifier_montant(
                attendu,
                calculateur.calculer(emprunt, dateRetour),
                "prevu le " + dateRetourPrevue + ", rendu le " + dateRetour);
    }

    private static Emprunt emprunt(Categorie categorie, TypeDocument type) {
        return new Emprunt(
                new Adherent("A-001", "Camille Martin", categorie),
                new Document("D-001", "Document de test", type),
                DATE_EMPRUNT,
                DATE_RETOUR_PREVUE);
    }

    private static void verifier_montant(String attendu, BigDecimal obtenu, String contexte) {
        assertNotNull(obtenu, contexte);
        assertEquals(
                0,
                new BigDecimal(attendu).compareTo(obtenu),
                () -> contexte + " : attendu " + attendu + ", obtenu " + obtenu);
    }
}
