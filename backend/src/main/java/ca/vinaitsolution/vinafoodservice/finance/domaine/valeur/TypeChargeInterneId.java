package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Valeur du référentiel des types de charges internes que le tenant a désigné (ADR 0005). */
public record TypeChargeInterneId(UUID valeur) {

    public TypeChargeInterneId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
