package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Article d'un fournisseur pour une denrée ; référence logique vers le module catalogue. */
public record ArticleId(UUID valeur) {

    public ArticleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
