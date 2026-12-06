package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Site du tenant : référence logique vers le module organisation. */
public record SiteId(UUID valeur) {

    public SiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
