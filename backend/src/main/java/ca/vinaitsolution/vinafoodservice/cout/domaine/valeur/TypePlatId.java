package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de plat : valeur du catalogue que le tenant a désigné pour le bottin (ADR 0005). */
public record TypePlatId(UUID valeur) {

    public TypePlatId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
