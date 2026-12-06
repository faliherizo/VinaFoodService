package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Site (installation) qui commande ; référence logique vers le module organisation. */
public record SiteId(UUID valeur) {

    public SiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
