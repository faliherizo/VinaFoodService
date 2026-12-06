package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.math.BigDecimal;
import java.util.Objects;

/** Portions servies et portions perdues d'un mets sur une fenêtre (VF-13) : de quoi fonder son taux de pertes. */
public record ProductionObserveeVue(BigDecimal servies, BigDecimal perdues) {

    public ProductionObserveeVue {
        Objects.requireNonNull(servies, "servies");
        Objects.requireNonNull(perdues, "perdues");
    }

    /** Portions produites : servies et perdues. */
    public BigDecimal produites() {
        return servies.add(perdues);
    }
}
