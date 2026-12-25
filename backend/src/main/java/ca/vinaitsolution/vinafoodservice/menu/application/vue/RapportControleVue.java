package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Contrôle d'un cycle, à la date des prix des intervalles de coût, par les règles figées à son approbation ({@code reglesFigeesLe},
 * VF-90) ou, sinon, par les règles actives qui visent son site.
 */
public record RapportControleVue(LocalDate date, RapportControle rapport, Optional<Instant> reglesFigeesLe) {

    public RapportControleVue {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(reglesFigeesLe, "reglesFigeesLe");
    }

    /** Contrôle par les règles actives. */
    public RapportControleVue(LocalDate date, RapportControle rapport) {
        this(date, rapport, Optional.empty());
    }
}
