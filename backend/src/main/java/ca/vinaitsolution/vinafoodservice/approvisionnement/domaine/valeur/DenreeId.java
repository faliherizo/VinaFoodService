package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Denrée du catalogue ; référence logique vers le module catalogue. */
public record DenreeId(UUID valeur) {

    public DenreeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
