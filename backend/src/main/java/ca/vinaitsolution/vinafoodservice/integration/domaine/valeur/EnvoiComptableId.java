package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un envoi au système comptable (VF-27). */
public record EnvoiComptableId(UUID valeur) {

    public EnvoiComptableId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
