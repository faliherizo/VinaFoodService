package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record TypeIdentifiantId(UUID valeur) {

    public TypeIdentifiantId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
