package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une catégorie de denrée : valeur du catalogue que le tenant a désigné (référence logique vers referentiel). */
public record CategorieId(UUID valeur) {

    public CategorieId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
