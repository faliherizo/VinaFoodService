package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Article d'un fournisseur (référence logique vers catalogue). */
public record ArticleId(UUID valeur) {

    public ArticleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
