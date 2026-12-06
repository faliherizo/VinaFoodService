package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Popularité prévue des repas d'un cycle, à partir d'une date (absente : le jour de l'horloge) (VF-17). */
public record PopularitesCycleRequete(LocataireId locataire, CycleId cycle, Optional<LocalDate> date) {

    public PopularitesCycleRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(date, "date");
    }
}
