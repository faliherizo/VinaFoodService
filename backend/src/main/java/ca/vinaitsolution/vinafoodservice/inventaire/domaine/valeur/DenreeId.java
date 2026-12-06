package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Denrée inventoriée (référence logique vers le module catalogue). */
public record DenreeId(UUID valeur) {

    public DenreeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
