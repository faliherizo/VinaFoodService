package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une recette (un mets) du bottin du tenant. */
public record RecetteId(UUID valeur) {

    public RecetteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
