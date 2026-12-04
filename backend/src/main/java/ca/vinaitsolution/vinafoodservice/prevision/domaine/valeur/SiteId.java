package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Site du tenant où un contingent est cédulé : référence logique vers le module organisation. */
public record SiteId(UUID valeur) {

    public SiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
