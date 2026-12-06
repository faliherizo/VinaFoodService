package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une production : un mets d'un repas d'un site (VF-13). */
public record ProductionId(UUID valeur) {

    public ProductionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
