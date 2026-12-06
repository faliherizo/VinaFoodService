package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Mets produit : recette du bottin ayant une version active (référence logique vers le module recette). */
public record RecetteId(UUID valeur) {

    public RecetteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
