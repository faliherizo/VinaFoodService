package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Recommandations d'une stratégie (absente : la première offerte) pour un cycle, sur un horizon à partir d'une date (absente : le jour
 * de l'horloge) et d'un nombre de jours (absent : {@value ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon#PAR_DEFAUT}).
 */
public record RecommanderRequete(LocataireId locataire, CycleId cycle, Optional<String> strategie, Periode periode) {

    /** Premier jour et nombre de jours de l'horizon, facultatifs. */
    public record Periode(Optional<LocalDate> date, Optional<Integer> horizonJours) {

        public Periode {
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(horizonJours, "horizonJours");
        }

        /** Horizon demandé : à partir de la date (absente : aujourd'hui), du nombre de jours (absent : par défaut). */
        public Horizon horizon(LocalDate aujourdhui) {
            return new Horizon(date.orElse(aujourdhui), horizonJours.orElse(Horizon.PAR_DEFAUT));
        }
    }

    public RecommanderRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(periode, "periode");
    }
}
