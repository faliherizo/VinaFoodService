package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Catalogue du module referentiel que le tenant a désigné pour un usage (types de site ou de lieu de stockage) ; référence logique. */
public record CatalogueTypesId(UUID valeur) {

    public CatalogueTypesId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
