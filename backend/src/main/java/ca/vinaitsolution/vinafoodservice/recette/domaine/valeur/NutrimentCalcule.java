package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Quantité d'un nutriment par portion, au millième ; {@code estComplet} si chaque ingrédient a été pesé et le déclare, sinon
 * {@code denreesManquantes} nomme les denrées dont l'apport manque (ADR 0118).
 */
public record NutrimentCalcule(String nutriment, BigDecimal parPortion, boolean estComplet, List<String> denreesManquantes) {

    public NutrimentCalcule {
        Objects.requireNonNull(nutriment, "nutriment");
        Objects.requireNonNull(parPortion, "parPortion");
        denreesManquantes = List.copyOf(denreesManquantes);
    }
}
