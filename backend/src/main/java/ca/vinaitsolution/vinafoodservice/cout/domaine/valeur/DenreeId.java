package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Denrée du catalogue, référence logique. */
public record DenreeId(UUID valeur) {

    public DenreeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
