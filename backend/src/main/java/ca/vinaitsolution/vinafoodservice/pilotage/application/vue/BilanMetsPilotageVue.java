package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Bilan d'un mets produit à un repas d'un jour (EF-63, VF-39) : portions produites, servies, mises en surplus et perdues. */
public record BilanMetsPilotageVue(LocalDate jour, UUID typeRepasId, Mets mets, BigDecimal produites, Sorties sorties) {

    /** Mets : recette et nom. */
    public record Mets(UUID recetteId, String nom) {

        public Mets {
            Objects.requireNonNull(recetteId, "recetteId");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Ce qui est sorti de la production : servi, en surplus, perdu. */
    public record Sorties(BigDecimal servies, BigDecimal surplus, BigDecimal perdues) {

        public Sorties {
            Objects.requireNonNull(servies, "servies");
            Objects.requireNonNull(surplus, "surplus");
            Objects.requireNonNull(perdues, "perdues");
        }

        public BigDecimal total() {
            return servies.add(surplus).add(perdues);
        }
    }

    public BilanMetsPilotageVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(produites, "produites");
        Objects.requireNonNull(sorties, "sorties");
    }
}
