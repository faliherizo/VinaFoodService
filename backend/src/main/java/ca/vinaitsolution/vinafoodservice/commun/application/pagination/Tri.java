package ca.vinaitsolution.vinafoodservice.commun.application.pagination;

import java.util.Objects;

/** Tri sur un champ de liste blanche (énumération propre à chaque lecture), jamais sur un texte reçu. */
public record Tri<C extends Enum<C>>(C champ, boolean estDecroissant) {

    public Tri {
        Objects.requireNonNull(champ, "champ");
    }
}
