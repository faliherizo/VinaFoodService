package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.util.Objects;

/** Coût par portion d'un mets ; partiel si des ingrédients n'ont pas d'offre (un minimum, jamais un coût compté à 0 $). */
public record CoutPortionVue(BigDecimal coutParPortion, boolean estPartiel) {

    public CoutPortionVue {
        Objects.requireNonNull(coutParPortion, "coutParPortion");
    }
}
