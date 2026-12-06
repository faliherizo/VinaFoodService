package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Période d'un rapport, bornes incluses (EF-13). */
public record Periode(LocalDate debut, LocalDate fin) {

    public Periode {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (fin.isBefore(debut)) {
            throw new IllegalArgumentException("Une période finit au plus tôt le jour où elle commence");
        }
    }

    /**
     * Jour de référence des coûts de la période (ADR 0128) : son dernier jour, ramené à aujourd'hui pour la période en cours (aucun
     * prix futur), et à son premier jour pour une période à venir.
     */
    public LocalDate dateReference(LocalDate aujourdhui) {
        if (aujourdhui.isBefore(debut)) {
            return debut;
        }
        return fin.isAfter(aujourdhui) ? aujourdhui : fin;
    }
}
