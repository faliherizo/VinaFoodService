package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un lot de reprise des données (VF-29). */
public record LotRepriseId(UUID valeur) {

    public LotRepriseId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
