package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un article d'un fournisseur (format de vente d'une denrée). */
public record ArticleId(UUID valeur) {

    public ArticleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
