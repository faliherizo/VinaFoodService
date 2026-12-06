package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de plat d'un mets (grillade, casserole, santé…), valeur du catalogue que le tenant a désigné pour les recettes (ADR 0005). */
public record TypePlatId(UUID valeur) implements Comparable<TypePlatId> {

    public TypePlatId {
        Objects.requireNonNull(valeur, "valeur");
    }

    @Override
    public int compareTo(TypePlatId autre) {
        return valeur.compareTo(autre.valeur);
    }
}
