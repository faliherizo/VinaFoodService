package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record FormulaireId(UUID valeur) {

    public FormulaireId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
