package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

import java.util.Objects;

/** Dernier maillon de la chaîne d'un tenant : rang et empreinte ; la chaîne vide part du rang 0 et d'une empreinte nulle. */
public record TeteChaine(long rang, String empreinte) {

    public static final TeteChaine INITIALE = new TeteChaine(0, "0".repeat(64));

    public TeteChaine {
        Objects.requireNonNull(empreinte, "empreinte");
        if (rang < 0) {
            throw new IllegalArgumentException("rang négatif");
        }
    }
}
