package fr.tilleuls.mediatheque.emprunt;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceEmpruntTest {

    private static final LocalDate JEUDI = LocalDate.of(2026, 11, 26);
    private static final LocalDate LUNDI = LocalDate.of(2026, 11, 23);

    private final EmpruntRepository repository = new EmpruntRepositoryEnMemoire();
    private final ServiceEmprunt service = new ServiceEmprunt(repository, horlogeFigeeAu(JEUDI));

    private final Adherent adulte = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);

    @Test
    void un_livre_est_emprunte_pour_trois_semaines() {
        Emprunt emprunt = service.emprunter(adulte, livre("L-0001"));

        assertEquals(LocalDate.of(2026, 12, 17), emprunt.dateRetourPrevue());
    }

    @Test
    void une_bd_est_empruntee_pour_deux_semaines() {
        Emprunt emprunt = service.emprunter(adulte, new Document("B-0001", "Astérix chez les Bretons", TypeDocument.BD));

        assertEquals(LocalDate.of(2026, 12, 10), emprunt.dateRetourPrevue());
    }

    @Test
    void un_dvd_est_emprunte_pour_une_semaine() {
        Emprunt emprunt = service.emprunter(adulte, new Document("V-0001", "Le Voyage de Chihiro", TypeDocument.DVD));

        assertEquals(LocalDate.of(2026, 12, 3), emprunt.dateRetourPrevue());
    }

    @Test
    void un_livre_emprunte_un_lundi_est_a_rendre_le_mardi() {
        ServiceEmprunt serviceDuLundi = new ServiceEmprunt(repository, horlogeFigeeAu(LUNDI));

        Emprunt emprunt = serviceDuLundi.emprunter(adulte, livre("L-0001"));

        assertEquals(LocalDate.of(2026, 12, 15), emprunt.dateRetourPrevue());
    }

    @Test
    void un_document_deja_emprunte_est_refuse() {
        Adherent autre = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        service.emprunter(adulte, livre("L-0001"));

        assertThrows(EmpruntRefuseException.class, () -> service.emprunter(autre, livre("L-0001")));
    }

    @Test
    void un_adulte_ne_peut_pas_depasser_cinq_emprunts() {
        for (int i = 1; i <= 5; i++) {
            service.emprunter(adulte, livre("L-000" + i));
        }

        assertThrows(EmpruntRefuseException.class, () -> service.emprunter(adulte, livre("L-0006")));
    }

    @Test
    void un_etudiant_peut_emprunter_jusqu_a_huit_documents() {
        Adherent etudiant = new Adherent("S-0310", "Nadia Benali", Categorie.ETUDIANT);
        for (int i = 1; i <= 8; i++) {
            service.emprunter(etudiant, livre("L-010" + i));
        }

        assertThrows(EmpruntRefuseException.class, () -> service.emprunter(etudiant, livre("L-0109")));
    }

    @Test
    void un_enfant_ne_peut_pas_depasser_trois_emprunts() {
        Adherent enfant = new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);
        service.emprunter(enfant, livre("L-0201"));
        service.emprunter(enfant, livre("L-0202"));
        service.emprunter(enfant, livre("L-0203"));

        EmpruntRefuseException refus = assertThrows(EmpruntRefuseException.class,
                () -> service.emprunter(enfant, livre("L-0204")));
        assertEquals("Quota atteint pour l'adhérent E-0007 (3 emprunts maximum)", refus.getMessage());
    }

    @Test
    void les_emprunts_d_un_autre_adherent_ne_comptent_pas_dans_le_quota() {
        Adherent autre = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        for (int i = 1; i <= 5; i++) {
            service.emprunter(autre, livre("L-030" + i));
        }

        Emprunt emprunt = service.emprunter(adulte, livre("L-0306"));

        assertEquals(adulte, emprunt.adherent());
    }

    @Test
    void un_retour_prevu_un_dimanche_est_reporte_au_mardi() {
        LocalDate dimanche = LocalDate.of(2026, 5, 10);

        assertEquals(LocalDate.of(2026, 5, 12), ServiceEmprunt.premierJourDOuverture(dimanche));
    }

    @Test
    void un_retour_prevu_un_samedi_n_est_pas_reporte() {
        LocalDate samedi = LocalDate.of(2026, 5, 9);

        assertEquals(samedi, ServiceEmprunt.premierJourDOuverture(samedi));
    }

    private static Clock horlogeFigeeAu(LocalDate date) {
        ZoneId paris = ZoneId.of("Europe/Paris");
        return Clock.fixed(date.atStartOfDay(paris).toInstant(), paris);
    }

    private static Document livre(String code) {
        return new Document(code, "Livre " + code, TypeDocument.LIVRE);
    }
}
