package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Site dont le cycle planifie les menus : référence logique vers le module organisation. */
public record SiteId(UUID valeur) {

    public SiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
