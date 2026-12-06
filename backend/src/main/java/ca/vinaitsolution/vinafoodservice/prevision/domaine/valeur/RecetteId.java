package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Mets du bottin servi à un repas (VF-17), référence logique vers le module recette. */
public record RecetteId(UUID valeur) {

    public RecetteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
