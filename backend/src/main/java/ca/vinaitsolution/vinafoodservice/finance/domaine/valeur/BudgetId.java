package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Budget d'un site pour un exercice (VF-22, EF-51). */
public record BudgetId(UUID valeur) {

    public BudgetId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
