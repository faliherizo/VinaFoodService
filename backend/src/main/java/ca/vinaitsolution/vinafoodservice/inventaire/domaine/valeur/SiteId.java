package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Site de l'inventaire (référence logique vers le module organisation). */
public record SiteId(UUID valeur) {

    public SiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
