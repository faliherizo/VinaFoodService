package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Catalogue du module referentiel que le tenant a désigné pour typer ses installations (MT-04) ; référence logique. */
public record CatalogueTypesId(UUID valeur) {

    public CatalogueTypesId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
