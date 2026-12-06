package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de repas : valeur du catalogue que le tenant désigne pour {@code menu.types-repas} (ADR 0005). */
public record TypeRepasId(UUID valeur) implements Comparable<TypeRepasId> {

    public TypeRepasId {
        Objects.requireNonNull(valeur, "valeur");
    }

    @Override
    public int compareTo(TypeRepasId autre) {
        return valeur.compareTo(autre.valeur);
    }
}
