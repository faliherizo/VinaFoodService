package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de plat d'un mets : valeur du catalogue que le tenant désigne pour les types de plat du bottin. */
public record TypePlatId(UUID valeur) {

    public TypePlatId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
