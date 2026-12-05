package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Article d'un fournisseur au catalogue, référence logique. */
public record ArticleId(UUID valeur) {

    public ArticleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
