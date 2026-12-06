package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un surplus enregistré au registre (VF-13, EF-45). */
public record SurplusId(UUID valeur) {

    public SurplusId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
