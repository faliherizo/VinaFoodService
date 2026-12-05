package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Ingrédient à chiffrer : son rang dans la recette, sa denrée et sa quantité dans l'unité principale de la denrée ; quantité absente
 * si l'unité de la recette ne se convertit pas (ADR 0108).
 */
public record LigneACouter(int rang, DenreeId denree, Optional<BigDecimal> quantite) {

    public LigneACouter {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
    }
}
