package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une plage réseau interne du tenant. */
public record PlageReseauId(UUID valeur) {

    public PlageReseauId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
