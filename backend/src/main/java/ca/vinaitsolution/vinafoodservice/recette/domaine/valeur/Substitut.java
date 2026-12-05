package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;

/**
 * Substitut d'une composante (EF-02) : une autre denrée de la même catégorie et sa propre quantité pour les portions de base
 * (100 g de tofu ne remplacent pas forcément 100 g de poulet).
 */
public record Substitut(DenreeId denree, Quantite quantite) {

    public Substitut {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
    }
}
