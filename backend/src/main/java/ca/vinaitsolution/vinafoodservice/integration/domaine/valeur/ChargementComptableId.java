package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un chargement de données comptables (VF-27). */
public record ChargementComptableId(UUID valeur) {

    public ChargementComptableId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
