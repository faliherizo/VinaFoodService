package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de repas, valeur du catalogue que le tenant a désigné pour les types de repas (VF-16). */
public record TypeRepasId(UUID valeur) {

    public TypeRepasId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
