package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PeriodesCloses;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DateOuverture;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Date d'ouverture d'un lot d'inventaire, à l'horloge de l'application, et ce que la clôture des périodes en dit (VF-64). */
public class CalendrierOuverture {

    private final PeriodesCloses periodes;
    private final Horloge horloge;

    public CalendrierOuverture(PeriodesCloses periodes, Horloge horloge) {
        this.periodes = Objects.requireNonNull(periodes, "periodes");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** Date retenue et, à l'instant de la lecture, si sa période est close. */
    public record Ouverture(DateOuverture date, boolean estClose) {
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code dateOuverture} si elle est
     *                                                                                      future
     */
    public Ouverture ouverture(LocataireId locataire, Optional<LocalDate> saisie) {
        LocalDate aujourdhui = horloge.aujourdhui();
        DateOuverture date = DateOuverture.saisie(saisie, aujourdhui, horloge.maintenant());
        return new Ouverture(date, periodes.estClose(locataire, date.jour(), aujourdhui));
    }
}
