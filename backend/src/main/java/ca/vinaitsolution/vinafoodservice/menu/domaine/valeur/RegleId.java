package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une règle de composition du tenant. */
public record RegleId(UUID valeur) {

    public RegleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
