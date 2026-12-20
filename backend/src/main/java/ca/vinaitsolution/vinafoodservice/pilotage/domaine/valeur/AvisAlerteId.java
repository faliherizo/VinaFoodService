package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un avis d'alerte (VF-50). */
public record AvisAlerteId(UUID valeur) {

    public AvisAlerteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
