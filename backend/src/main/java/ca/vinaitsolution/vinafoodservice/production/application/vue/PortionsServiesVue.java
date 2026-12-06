package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Portions servies d'un mets à un type de repas d'un site, sur une fenêtre (VF-24) ; nom du mets retenu à la dernière saisie lue. */
public record PortionsServiesVue(UUID siteId, UUID typeRepasId, UUID recetteId, String nomMets, BigDecimal portions) {

    public PortionsServiesVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nomMets, "nomMets");
        Objects.requireNonNull(portions, "portions");
    }
}
