package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Imputation budgétaire en échec, consignée dans la file de reprise (VF-41). */
public record ImputationEnEchecId(UUID valeur) {

    public ImputationEnEchecId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
