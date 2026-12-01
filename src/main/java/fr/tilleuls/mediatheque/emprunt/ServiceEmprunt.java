package fr.tilleuls.mediatheque.emprunt;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;

public class ServiceEmprunt {

    private final EmpruntRepository repository;
    private final Clock horloge;

    public ServiceEmprunt(EmpruntRepository repository) {
        this(repository, Clock.systemDefaultZone());
    }

    public ServiceEmprunt(EmpruntRepository repository, Clock horloge) {
        this.repository = repository;
        this.horloge = horloge;
    }

    public Emprunt emprunter(Adherent adherent, Document document) {
        if (repository.estEmprunte(document.code())) {
            throw new EmpruntRefuseException("Le document " + document.code() + " est déjà emprunté");
        }
        int quota = adherent.categorie().quota();
        if (repository.nombreEmpruntsEnCours(adherent.numero()) >= quota) {
            throw new EmpruntRefuseException(
                    "Quota atteint pour l'adhérent " + adherent.numero() + " (" + quota + " emprunts maximum)");
        }

        LocalDate aujourdhui = LocalDate.now(horloge);
        LocalDate retourPrevu = premierJourDOuverture(aujourdhui.plusDays(document.type().dureeEmpruntJours()));
        Emprunt emprunt = new Emprunt(adherent, document, aujourdhui, retourPrevu);
        repository.enregistrer(emprunt);
        return emprunt;
    }

    /**
     * La médiathèque est fermée le dimanche et le lundi : une date qui tombe
     * un de ces jours est reportée au mardi.
     */
    public static LocalDate premierJourDOuverture(LocalDate date) {
        LocalDate jour = date;
        while (jour.getDayOfWeek() == DayOfWeek.SUNDAY || jour.getDayOfWeek() == DayOfWeek.MONDAY) {
            jour = jour.plusDays(1);
        }
        return jour;
    }
}
