package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une photographie de recette (EF-07). */
public record PhotoId(UUID valeur) {

    public PhotoId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
