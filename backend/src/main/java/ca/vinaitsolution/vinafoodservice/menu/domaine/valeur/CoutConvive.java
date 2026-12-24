package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Coût par convive d'un repas (VF-89, ADR 0121, 0204) : le montant exact, la part de chaque choix dans l'ordre servi (fractions dont
 * la somme vaut 1 ; aucune pour un repas vide) et l'origine de ces parts — les facteurs publiés du calcul (ADR 0104).
 */
public record CoutConvive(MontantPrevu montant, List<BigDecimal> parts, Ponderation ponderation) {

    public CoutConvive {
        Objects.requireNonNull(montant, "montant");
        parts = List.copyOf(parts);
        Objects.requireNonNull(ponderation, "ponderation");
    }
}
