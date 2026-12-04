package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type d'un lieu de stockage : valeur du catalogue que le tenant a désigné pour ces types (ADR 0005), jamais une énumération. */
public record TypeLieuId(UUID valeur) {

    public TypeLieuId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
