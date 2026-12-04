package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type d'un facteur de prévision, valeur du catalogue désigné pour sa nature (VF-16). */
public record TypeFacteurId(UUID valeur) {

    public TypeFacteurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
