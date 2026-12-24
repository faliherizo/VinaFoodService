package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;

/** Mets tel qu'il est servi à un repas (VF-89) : la recette et sa variante (la composition prévue s'il n'en a pas). */
public record MetsServi(RecetteId recette, VarianteServie variante) {

    public MetsServi {
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(variante, "variante");
    }

    /** Le mets servi selon sa composition prévue. */
    public static MetsServi prevu(RecetteId recette) {
        return new MetsServi(recette, VarianteServie.PREVUE);
    }
}
