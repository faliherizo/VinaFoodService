package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;

/** Ingrédient laissé hors de la valeur nutritive, nommé avec sa cause plutôt que compté à 0 (ADR 0104, 0118). */
public record IngredientExclu(int rang, String nom, CauseExclusion cause) {

    public IngredientExclu {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(cause, "cause");
    }
}
