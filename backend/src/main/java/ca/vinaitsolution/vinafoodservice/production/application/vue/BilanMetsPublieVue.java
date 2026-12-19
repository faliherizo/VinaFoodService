package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Bilan d'un mets produit à un repas d'un jour (VF-39) : portions produites, et ce qui en est sorti — servies, mises en surplus,
 * perdues (pertes en vigueur du mets à ce repas).
 */
public record BilanMetsPublieVue(LocalDate jour, UUID typeRepasId, UUID recetteId, String nomMets, Portions portions) {

    /** Portions produites, servies (zéro si non saisies), en surplus et perdues. */
    public record Portions(BigDecimal produites, BigDecimal servies, BigDecimal surplus, BigDecimal perdues) {

        public Portions {
            Objects.requireNonNull(produites, "produites");
            Objects.requireNonNull(servies, "servies");
            Objects.requireNonNull(surplus, "surplus");
            Objects.requireNonNull(perdues, "perdues");
        }
    }

    public BilanMetsPublieVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nomMets, "nomMets");
        Objects.requireNonNull(portions, "portions");
    }
}
