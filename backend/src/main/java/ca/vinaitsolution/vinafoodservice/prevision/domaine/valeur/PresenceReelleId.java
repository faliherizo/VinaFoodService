package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une présence réelle saisie (VF-16). */
public record PresenceReelleId(UUID valeur) {

    public PresenceReelleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
