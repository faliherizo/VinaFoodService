package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Portions servies d'un mets à un type de repas d'un site pendant une période (VF-24, couche anticorruption vers la production). */
public record MetsServiVue(UUID siteId, UUID typeRepasId, UUID recetteId, String nom, BigDecimal portions) {

    public MetsServiVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(portions, "portions");
    }
}
