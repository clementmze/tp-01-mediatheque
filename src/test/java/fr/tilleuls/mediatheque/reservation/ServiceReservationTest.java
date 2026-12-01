package fr.tilleuls.mediatheque.reservation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepository;
import fr.tilleuls.mediatheque.emprunt.EmpruntRepositoryEnMemoire;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Non testé car la spécification ne tranche pas : le calcul de la date limite (R9) quand le traitement
 * du matin n'a pas été lancé le lendemain exact de la date limite (par exemple, date limite un samedi
 * et traitement lancé seulement le mardi).
 */
class ServiceReservationTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    // Repères : le 10/11/2026 est un mardi, le 19/11/2026 un jeudi.
    private static final LocalDate MARDI_10 = LocalDate.of(2026, 11, 10);
    private static final LocalDate JEUDI_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate MARDI_17 = LocalDate.of(2026, 11, 17);
    private static final LocalDate MERCREDI_18 = LocalDate.of(2026, 11, 18);
    private static final LocalDate JEUDI_19 = LocalDate.of(2026, 11, 19);
    private static final LocalDate VENDREDI_20 = LocalDate.of(2026, 11, 20);
    private static final LocalDate SAMEDI_21 = LocalDate.of(2026, 11, 21);
    private static final LocalDate MARDI_24 = LocalDate.of(2026, 11, 24);
    private static final LocalDate MERCREDI_25 = LocalDate.of(2026, 11, 25);
    private static final LocalDate JEUDI_26 = LocalDate.of(2026, 11, 26);
    private static final LocalDate SAMEDI_28 = LocalDate.of(2026, 11, 28);

    private final Adherent dupont = new Adherent("A001", "Mme Dupont", Categorie.ADULTE);
    private final Adherent petit = new Adherent("A002", "M. Petit", Categorie.ADULTE);
    private final Adherent leroy = new Adherent("A003", "Mme Leroy", Categorie.ADULTE);
    private final Adherent etudiant = new Adherent("A004", "Karim", Categorie.ETUDIANT);
    private final Adherent enfant = new Adherent("A005", "Zoé", Categorie.ENFANT);

    private final Document miserables = new Document("L001", "Les Misérables", TypeDocument.LIVRE);
    private final Document asterix = new Document("B001", "Astérix le Gaulois", TypeDocument.BD);
    private final Document amelie = new Document("D001", "Amélie Poulain", TypeDocument.DVD);
    private final Document germinal = new Document("L002", "Germinal", TypeDocument.LIVRE);

    private ReservationRepository reservations;
    private EmpruntRepository emprunts;
    private HorlogeReglable horloge;
    private ServiceReservation service;

    @BeforeEach
    void preparer() {
        reservations = new ReservationRepositoryEnMemoire();
        emprunts = new EmpruntRepositoryEnMemoire();
        horloge = new HorlogeReglable(MARDI_10);
        service = new ServiceReservation(reservations, emprunts, horloge);
    }

    // ---------------------------------------------------------------- R1

    @Test
    void r1_un_document_emprunte_peut_etre_reserve() {
        emprunter(miserables);

        Reservation reservation = service.reserver(petit, miserables);

        assertNotNull(reservation);
        assertEquals(petit, reservation.adherent());
        assertEquals(miserables, reservation.document());
    }

    @Test
    void r1_un_document_disponible_en_rayon_ne_peut_pas_etre_reserve() {
        assertRefusee(petit, miserables);
        assertTrue(reservations.toutes().isEmpty());
    }

    @Test
    void r1_l_emprunt_d_un_autre_document_ne_permet_pas_de_reserver() {
        emprunter(asterix);

        assertRefusee(petit, miserables);
        assertTrue(reservations.toutes().isEmpty());
    }

    // ---------------------------------------------------------------- R2

    @Test
    void r2_un_adherent_ne_peut_pas_reserver_deux_fois_un_document_deja_en_attente() {
        emprunter(miserables);
        service.reserver(petit, miserables);

        assertRefusee(petit, miserables);
        assertEquals(1, reservations.toutes().size());
    }

    @Test
    @Disabled("En attente de Nadia : une réservation disponible est-elle « en cours » ?")
    void r2_un_adherent_ne_peut_pas_reserver_a_nouveau_un_document_mis_de_cote_pour_lui() {
        emprunter(miserables);
        service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);

        assertRefusee(petit, miserables);
        assertEquals(1, reservations.toutes().size());
    }

    @Test
    void r2_un_adherent_peut_reserver_a_nouveau_apres_expiration() {
        emprunter(miserables);
        Reservation premiere = service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);

        Reservation seconde = service.reserver(petit, miserables);

        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.EN_ATTENTE, seconde.statut());
        assertEquals(List.of(premiere, seconde), reservations.duDocument(miserables.code()));
    }

    @Test
    void r2_deux_adherents_differents_peuvent_reserver_le_meme_document() {
        emprunter(miserables);
        service.reserver(petit, miserables);

        assertDoesNotThrow(() -> service.reserver(leroy, miserables));
    }

    @Test
    void r2_un_adherent_peut_reserver_deux_documents_differents() {
        emprunter(miserables);
        emprunter(asterix);
        service.reserver(petit, miserables);

        assertDoesNotThrow(() -> service.reserver(petit, asterix));
    }

    // ---------------------------------------------------------------- R3

    @Test
    void r3_un_adulte_peut_avoir_trois_reservations_en_cours() {
        verifierTroisReservationsMaximum(petit);
    }

    @Test
    void r3_un_etudiant_peut_avoir_trois_reservations_en_cours() {
        verifierTroisReservationsMaximum(etudiant);
    }

    @Test
    void r3_un_enfant_peut_avoir_une_seule_reservation_en_cours() {
        emprunterTout();
        assertDoesNotThrow(() -> service.reserver(enfant, miserables));

        assertRefusee(enfant, asterix);
        assertEquals(1, reservations.deLAdherent(enfant.numero()).size());
    }

    @Test
    @Disabled("En attente de Nadia : une réservation disponible est-elle « en cours » ?")
    void r3_une_reservation_disponible_compte_dans_le_maximum_d_un_adulte() {
        emprunterTout();
        service.reserver(petit, miserables);
        service.reserver(petit, asterix);
        service.reserver(petit, amelie);
        rendre(miserables, JEUDI_19);

        assertRefusee(petit, germinal);
        assertEquals(3, reservations.toutes().size());
    }

    @Test
    @Disabled("En attente de Nadia : une réservation disponible est-elle « en cours » ?")
    void r3_une_reservation_disponible_compte_dans_le_maximum_d_un_enfant() {
        emprunterTout();
        service.reserver(enfant, miserables);
        rendre(miserables, JEUDI_19);

        assertRefusee(enfant, asterix);
    }

    @Test
    void r3_une_reservation_expiree_ne_compte_plus_pour_un_adulte() {
        emprunterTout();
        service.reserver(petit, miserables);
        service.reserver(petit, asterix);
        service.reserver(petit, amelie);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);

        assertDoesNotThrow(() -> service.reserver(petit, germinal));
    }

    @Test
    void r3_une_reservation_expiree_ne_compte_plus_pour_un_enfant() {
        emprunterTout();
        service.reserver(enfant, miserables);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);

        assertDoesNotThrow(() -> service.reserver(enfant, asterix));
    }

    @Test
    void r3_les_reservations_des_autres_adherents_ne_comptent_pas() {
        emprunterTout();
        service.reserver(petit, miserables);
        service.reserver(petit, asterix);
        service.reserver(petit, amelie);

        assertDoesNotThrow(() -> service.reserver(leroy, germinal));
        assertDoesNotThrow(() -> service.reserver(enfant, germinal));
    }

    @Test
    void r1_r2_r3_chaque_motif_de_refus_a_son_propre_message() {
        emprunter(miserables);
        emprunter(asterix);
        emprunter(amelie);
        String messageR1 = assertRefusee(leroy, germinal);

        service.reserver(leroy, miserables);
        String messageR2 = assertRefusee(leroy, miserables);

        service.reserver(enfant, miserables);
        String messageR3 = assertRefusee(enfant, asterix);

        assertNotEquals(messageR1, messageR2);
        assertNotEquals(messageR1, messageR3);
        assertNotEquals(messageR2, messageR3);
    }

    // ---------------------------------------------------------------- R4

    @Test
    void r4_une_reservation_acceptee_est_en_attente_et_datee_du_jour() {
        emprunter(miserables);
        horloge.reglerAu(JEUDI_12);

        Reservation reservation = service.reserver(petit, miserables);

        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
        assertEquals(JEUDI_12, reservation.dateReservation());
        assertNull(reservation.dateLimiteRetrait());
    }

    @Test
    void r4_une_reservation_acceptee_est_enregistree() {
        emprunter(miserables);

        Reservation reservation = service.reserver(petit, miserables);

        assertEquals(List.of(reservation), reservations.toutes());
        assertEquals(List.of(reservation), reservations.duDocument(miserables.code()));
        assertEquals(List.of(reservation), reservations.deLAdherent(petit.numero()));
    }

    @Test
    void r4_les_reservations_faites_le_meme_jour_sont_servies_dans_l_ordre() {
        emprunter(miserables);
        Reservation premiere = service.reserver(leroy, miserables);
        Reservation deuxieme = service.reserver(petit, miserables);
        Reservation troisieme = service.reserver(etudiant, miserables);

        assertSame(premiere, rendre(miserables, MARDI_17).orElseThrow());
        expirerLe(SAMEDI_21); // date limite de la première : vendredi 20/11

        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.DISPONIBLE, deuxieme.statut());
        assertEquals(StatutReservation.EN_ATTENTE, troisieme.statut());

        expirerLe(MERCREDI_25); // date limite de la deuxième : mardi 24/11

        assertEquals(StatutReservation.EXPIREE, deuxieme.statut());
        assertEquals(StatutReservation.DISPONIBLE, troisieme.statut());
    }

    // ---------------------------------------------------------------- R5

    @Test
    void r5_au_retour_la_plus_ancienne_reservation_devient_disponible() {
        emprunter(miserables);
        Reservation ancienne = service.reserver(petit, miserables);
        horloge.reglerAu(JEUDI_12);
        Reservation recente = service.reserver(leroy, miserables);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_19);

        assertSame(ancienne, resultat.orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, ancienne.statut());
        assertEquals(StatutReservation.EN_ATTENTE, recente.statut());
        assertNull(recente.dateLimiteRetrait());
        assertEquals(
                StatutReservation.DISPONIBLE, reservations.duDocument(miserables.code()).get(0).statut());
    }

    @Test
    void r5_le_retour_ne_concerne_que_les_reservations_de_ce_document() {
        emprunter(miserables);
        emprunter(asterix);
        Reservation surAsterix = service.reserver(petit, asterix);
        Reservation surMiserables = service.reserver(leroy, miserables);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_19);

        assertSame(surMiserables, resultat.orElseThrow());
        assertEquals(StatutReservation.EN_ATTENTE, surAsterix.statut());
        assertNull(surAsterix.dateLimiteRetrait());
    }

    @Test
    void r5_une_reservation_expiree_n_est_pas_remise_a_disposition() {
        emprunter(miserables);
        Reservation expiree = service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);
        Reservation enAttente = service.reserver(leroy, miserables);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_26);

        assertSame(enAttente, resultat.orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, enAttente.statut());
        assertEquals(StatutReservation.EXPIREE, expiree.statut());
    }

    // ---------------------------------------------------------------- R6

    @Test
    void r6_retour_le_mardi_date_limite_le_vendredi() {
        verifierDateLimite(MARDI_17, VENDREDI_20);
    }

    @Test
    void r6_retour_le_mercredi_date_limite_le_samedi() {
        verifierDateLimite(MERCREDI_18, SAMEDI_21);
    }

    @Test
    void r6_retour_le_jeudi_date_limite_dimanche_reportee_au_mardi() {
        verifierDateLimite(JEUDI_19, MARDI_24);
    }

    @Test
    void r6_retour_le_vendredi_date_limite_lundi_reportee_au_mardi() {
        verifierDateLimite(VENDREDI_20, MARDI_24);
    }

    @Test
    void r6_retour_le_samedi_date_limite_le_mardi() {
        verifierDateLimite(SAMEDI_21, MARDI_24);
    }

    @Test
    void r6_la_date_limite_peut_tomber_l_annee_suivante() {
        // mardi 29/12/2026 + 3 jours = vendredi 01/01/2027
        verifierDateLimite(LocalDate.of(2026, 12, 29), LocalDate.of(2027, 1, 1));
    }

    @Test
    void r6_le_report_au_mardi_fonctionne_au_changement_d_annee() {
        // jeudi 31/12/2026 + 3 jours = dimanche 03/01/2027, reporté au mardi 05/01/2027
        verifierDateLimite(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 5));
    }

    // ---------------------------------------------------------------- R7

    @Test
    void r7_sans_aucune_reservation_il_ne_se_passe_rien() {
        emprunter(miserables);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_19);

        assertTrue(resultat.isEmpty());
        assertTrue(reservations.toutes().isEmpty());
    }

    @Test
    void r7_avec_des_reservations_sur_un_autre_document_seulement_il_ne_se_passe_rien() {
        emprunter(miserables);
        emprunter(asterix);
        Reservation surAsterix = service.reserver(petit, asterix);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_19);

        assertTrue(resultat.isEmpty());
        assertEquals(StatutReservation.EN_ATTENTE, surAsterix.statut());
    }

    @Test
    void r7_avec_seulement_une_reservation_expiree_il_ne_se_passe_rien() {
        emprunter(miserables);
        Reservation expiree = service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);

        Optional<Reservation> resultat = rendre(miserables, JEUDI_26);

        assertTrue(resultat.isEmpty());
        assertEquals(StatutReservation.EXPIREE, expiree.statut());
    }

    @Test
    @Disabled("En attente de Nadia : que faire si on rend un document déjà mis de côté ?")
    void r7_avec_seulement_une_reservation_deja_disponible_il_ne_se_passe_rien() {
        emprunter(miserables);
        Reservation disponible = service.reserver(petit, miserables);
        rendre(miserables, MARDI_17);

        Optional<Reservation> resultat = rendre(miserables, MERCREDI_18);

        assertTrue(resultat.isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
        assertEquals(VENDREDI_20, disponible.dateLimiteRetrait());
    }

    // ---------------------------------------------------------------- R8

    @Test
    void r8_une_reservation_est_encore_valable_avant_sa_date_limite() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();

        assertTrue(expirerLe(SAMEDI_21).isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
    }

    @Test
    void r8_une_reservation_est_encore_valable_le_jour_de_sa_date_limite() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();

        assertTrue(expirerLe(MARDI_24).isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
        assertEquals(MARDI_24, reservation.dateLimiteRetrait());
    }

    @Test
    void r8_une_reservation_expire_le_lendemain_de_sa_date_limite() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();

        List<Reservation> expirees = expirerLe(MERCREDI_25);

        assertEquals(List.of(reservation), expirees);
        assertEquals(StatutReservation.EXPIREE, reservation.statut());
    }

    @Test
    void r8_une_reservation_expire_aussi_si_le_traitement_est_lance_plus_tard() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();

        List<Reservation> expirees = expirerLe(SAMEDI_28);

        assertEquals(List.of(reservation), expirees);
        assertEquals(StatutReservation.EXPIREE, reservation.statut());
    }

    @Test
    void r8_une_reservation_en_attente_n_expire_jamais() {
        emprunter(miserables);
        Reservation reservation = service.reserver(petit, miserables);

        assertTrue(expirerLe(MARDI_10.plusYears(1)).isEmpty());
        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
    }

    @Test
    void r8_une_reservation_deja_expiree_n_est_pas_renvoyee_une_seconde_fois() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();
        expirerLe(MERCREDI_25);

        assertTrue(expirerLe(MERCREDI_25).isEmpty());
        assertTrue(expirerLe(JEUDI_26).isEmpty());
        assertEquals(StatutReservation.EXPIREE, reservation.statut());
    }

    @Test
    void r8_seules_les_reservations_dont_la_date_limite_est_passee_expirent() {
        emprunter(miserables);
        emprunter(asterix);
        Reservation passee = service.reserver(petit, miserables);
        Reservation valable = service.reserver(leroy, asterix);
        rendre(miserables, MARDI_17); // date limite : vendredi 20/11
        rendre(asterix, MERCREDI_18); // date limite : samedi 21/11

        List<Reservation> expirees = expirerLe(SAMEDI_21);

        assertEquals(List.of(passee), expirees);
        assertEquals(StatutReservation.EXPIREE, passee.statut());
        assertEquals(StatutReservation.DISPONIBLE, valable.statut());
    }

    @Test
    void r8_sans_aucune_reservation_le_traitement_ne_renvoie_rien() {
        assertTrue(service.expirerReservations().isEmpty());
    }

    // ---------------------------------------------------------------- R9

    @Test
    void r9_a_l_expiration_seule_la_reservation_suivante_devient_disponible() {
        emprunter(miserables);
        Reservation premiere = service.reserver(petit, miserables);
        Reservation deuxieme = service.reserver(leroy, miserables);
        Reservation troisieme = service.reserver(etudiant, miserables);
        rendre(miserables, JEUDI_19);

        List<Reservation> expirees = expirerLe(MERCREDI_25);

        assertEquals(List.of(premiere), expirees);
        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.DISPONIBLE, deuxieme.statut());
        assertEquals(SAMEDI_28, deuxieme.dateLimiteRetrait());
        assertEquals(StatutReservation.EN_ATTENTE, troisieme.statut());
        assertNull(troisieme.dateLimiteRetrait());
    }

    @Test
    void r9_rien_ne_change_dans_la_file_tant_que_la_reservation_n_a_pas_expire() {
        emprunter(miserables);
        service.reserver(petit, miserables);
        Reservation suivante = service.reserver(leroy, miserables);
        rendre(miserables, JEUDI_19);

        expirerLe(MARDI_24);

        assertEquals(StatutReservation.EN_ATTENTE, suivante.statut());
        assertNull(suivante.dateLimiteRetrait());
    }

    @Test
    void r9_la_date_limite_de_la_suivante_dimanche_est_reportee_au_mardi() {
        emprunter(miserables);
        Reservation premiere = enregistrerDisponible(petit, miserables, MERCREDI_25);
        Reservation suivante = service.reserver(leroy, miserables);

        // expiration le jeudi 26/11 : + 3 jours = dimanche 29/11, reporté au mardi 01/12
        expirerLe(JEUDI_26);

        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.DISPONIBLE, suivante.statut());
        assertEquals(LocalDate.of(2026, 12, 1), suivante.dateLimiteRetrait());
    }

    @Test
    void r9_la_date_limite_de_la_suivante_lundi_est_reportee_au_mardi() {
        emprunter(miserables);
        Reservation premiere = enregistrerDisponible(petit, miserables, JEUDI_26);
        Reservation suivante = service.reserver(leroy, miserables);

        // expiration le vendredi 27/11 : + 3 jours = lundi 30/11, reporté au mardi 01/12
        expirerLe(LocalDate.of(2026, 11, 27));

        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.DISPONIBLE, suivante.statut());
        assertEquals(LocalDate.of(2026, 12, 1), suivante.dateLimiteRetrait());
    }

    @Test
    void r9_une_reservation_en_attente_sur_un_autre_document_n_est_pas_mise_a_disposition() {
        emprunter(miserables);
        emprunter(asterix);
        Reservation surAsterix = service.reserver(leroy, asterix);
        Reservation surMiserables = service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);

        List<Reservation> expirees = expirerLe(MERCREDI_25);

        assertEquals(List.of(surMiserables), expirees);
        assertEquals(StatutReservation.EN_ATTENTE, surAsterix.statut());
        assertNull(surAsterix.dateLimiteRetrait());
    }

    @Test
    void r9_plusieurs_documents_peuvent_expirer_le_meme_matin() {
        emprunter(miserables);
        emprunter(asterix);
        Reservation petitMiserables = service.reserver(petit, miserables);
        Reservation leroyMiserables = service.reserver(leroy, miserables);
        Reservation leroyAsterix = service.reserver(leroy, asterix);
        Reservation petitAsterix = service.reserver(petit, asterix);
        rendre(miserables, JEUDI_19); // date limite : mardi 24/11
        rendre(asterix, VENDREDI_20); // date limite : mardi 24/11

        List<Reservation> expirees = expirerLe(MERCREDI_25);

        assertEquals(2, expirees.size());
        assertEquals(Set.of(petitMiserables, leroyAsterix), Set.copyOf(expirees));
        assertEquals(StatutReservation.DISPONIBLE, leroyMiserables.statut());
        assertEquals(SAMEDI_28, leroyMiserables.dateLimiteRetrait());
        assertEquals(StatutReservation.DISPONIBLE, petitAsterix.statut());
        assertEquals(SAMEDI_28, petitAsterix.dateLimiteRetrait());
    }

    @Test
    void r9_relancer_le_traitement_le_meme_jour_ne_change_rien() {
        emprunter(miserables);
        service.reserver(petit, miserables);
        Reservation deuxieme = service.reserver(leroy, miserables);
        Reservation troisieme = service.reserver(etudiant, miserables);
        rendre(miserables, JEUDI_19);
        expirerLe(MERCREDI_25);

        assertTrue(expirerLe(MERCREDI_25).isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, deuxieme.statut());
        assertEquals(SAMEDI_28, deuxieme.dateLimiteRetrait());
        assertEquals(StatutReservation.EN_ATTENTE, troisieme.statut());
    }

    @Test
    void r9_sans_reservation_suivante_l_expiration_se_fait_simplement() {
        Reservation reservation = reservationDisponibleJusquAuMardi24();

        List<Reservation> expirees = expirerLe(MERCREDI_25);

        assertEquals(List.of(reservation), expirees);
        assertEquals(List.of(reservation), reservations.toutes());
    }

    // ---------------------------------------------------------------- Exemple complet

    @Test
    void exemple_complet_de_la_specification_r1_r4_r5_r6_r8_r9() {
        // 1. Les Misérables est emprunté par Mme Dupont.
        emprunter(miserables);

        // 2. M. Petit le réserve le mardi 10/11, puis Mme Leroy le jeudi 12/11 (R1, R4).
        horloge.reglerAu(MARDI_10);
        Reservation deMPetit = service.reserver(petit, miserables);
        horloge.reglerAu(JEUDI_12);
        Reservation deMmeLeroy = service.reserver(leroy, miserables);
        assertEquals(StatutReservation.EN_ATTENTE, deMPetit.statut());
        assertEquals(MARDI_10, deMPetit.dateReservation());
        assertEquals(StatutReservation.EN_ATTENTE, deMmeLeroy.statut());
        assertEquals(JEUDI_12, deMmeLeroy.dateReservation());

        // 3. Retour le jeudi 19/11 : M. Petit a jusqu'au mardi 24/11 (R5, R6).
        Optional<Reservation> miseDeCote = rendre(miserables, JEUDI_19);
        assertSame(deMPetit, miseDeCote.orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, deMPetit.statut());
        assertEquals(MARDI_24, deMPetit.dateLimiteRetrait());
        assertEquals(StatutReservation.EN_ATTENTE, deMmeLeroy.statut());
        assertNull(deMmeLeroy.dateLimiteRetrait());

        // La réservation reste valable le 24/11 inclus (R8).
        assertTrue(expirerLe(MARDI_24).isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, deMPetit.statut());

        // 4. Le mercredi 25/11, elle expire ; Mme Leroy a jusqu'au samedi 28/11 (R8, R9).
        List<Reservation> expirees = expirerLe(MERCREDI_25);
        assertEquals(List.of(deMPetit), expirees);
        assertEquals(StatutReservation.EXPIREE, deMPetit.statut());
        assertEquals(StatutReservation.DISPONIBLE, deMmeLeroy.statut());
        assertEquals(SAMEDI_28, deMmeLeroy.dateLimiteRetrait());
    }

    // ---------------------------------------------------------------- Outils

    private void emprunter(Document document) {
        emprunts.enregistrer(new Emprunt(
                dupont, document, LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 24)));
    }

    private void emprunterTout() {
        emprunter(miserables);
        emprunter(asterix);
        emprunter(amelie);
        emprunter(germinal);
    }

    private Optional<Reservation> rendre(Document document, LocalDate jour) {
        horloge.reglerAu(jour);
        return service.documentRendu(document);
    }

    private List<Reservation> expirerLe(LocalDate jour) {
        horloge.reglerAu(jour);
        return service.expirerReservations();
    }

    private Reservation reservationDisponibleJusquAuMardi24() {
        emprunter(miserables);
        Reservation reservation = service.reserver(petit, miserables);
        rendre(miserables, JEUDI_19);
        return reservation;
    }

    private Reservation enregistrerDisponible(Adherent adherent, Document document, LocalDate dateLimite) {
        Reservation reservation = new Reservation(adherent, document, MARDI_10);
        reservation.mettreADisposition(dateLimite);
        reservations.enregistrer(reservation);
        return reservation;
    }

    private void verifierDateLimite(LocalDate jourDuRetour, LocalDate dateLimiteAttendue) {
        emprunter(miserables);
        Reservation reservation = service.reserver(petit, miserables);

        rendre(miserables, jourDuRetour);

        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
        assertEquals(dateLimiteAttendue, reservation.dateLimiteRetrait());
    }

    private void verifierTroisReservationsMaximum(Adherent adherent) {
        emprunterTout();
        assertDoesNotThrow(() -> service.reserver(adherent, miserables));
        assertDoesNotThrow(() -> service.reserver(adherent, asterix));
        assertDoesNotThrow(() -> service.reserver(adherent, amelie));

        assertRefusee(adherent, germinal);
        assertEquals(3, reservations.deLAdherent(adherent.numero()).size());
    }

    /** Vérifie que la réservation est refusée avec un message lisible, et renvoie ce message. */
    private String assertRefusee(Adherent adherent, Document document) {
        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class, () -> service.reserver(adherent, document));
        assertNotNull(refus.getMessage());
        assertFalse(refus.getMessage().isBlank());
        return refus.getMessage();
    }

    /** Horloge dont le test choisit le jour ; il y est toujours 9 h. */
    private static final class HorlogeReglable extends Clock {

        private final ZoneId zone;
        private Instant instant;

        HorlogeReglable(LocalDate jour) {
            this(jour.atTime(9, 0).atZone(ZONE).toInstant(), ZONE);
        }

        private HorlogeReglable(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void reglerAu(LocalDate jour) {
            instant = jour.atTime(9, 0).atZone(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId autreZone) {
            return new HorlogeReglable(instant, autreZone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
