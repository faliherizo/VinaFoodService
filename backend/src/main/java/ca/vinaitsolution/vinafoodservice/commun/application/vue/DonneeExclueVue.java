package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Donnée d'un repas exclue des calculs (EF-63, VF-39, ADR 0167) : la présence réelle ou la production du repas d'un type, à un site et
 * à un jour. Elle reste enregistrée et visible ; seuls les calculs qui la lisent l'écartent, en le publiant.
 */
public record DonneeExclueVue(Nature nature, UUID site, LocalDate jour, UUID typeRepas) {

    /** Donnée du repas écartée : sa présence réelle, ou sa production (portions produites, servies). */
    public enum Nature {
        PRESENCE,
        PRODUCTION
    }

    public DonneeExclueVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepas, "typeRepas");
    }
}
