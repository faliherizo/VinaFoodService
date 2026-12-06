package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Portions en surplus encore utilisables d'un mets à un site (VF-18). */
public record SurplusUtilisableVue(UUID recetteId, BigDecimal portions) {

    public SurplusUtilisableVue {
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(portions, "portions");
    }
}
