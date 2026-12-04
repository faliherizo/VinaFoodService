package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Allergène du catalogue désigné par le tenant (ADR 0005). */
public record AllergeneId(UUID valeur) {

    public AllergeneId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
