package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Coût estimé d'une proposition, au cent (ADR 0116) : somme des coûts par portion publiés des mets × portions. Partiel quand un mets
 * n'est pas entièrement chiffré ou qu'une denrée n'a pas de coût publié — c'est alors un minimum, jamais un coût compté à 0 $.
 */
public record CoutEstime(BigDecimal montant, boolean estPartiel) {

    public CoutEstime {
        Objects.requireNonNull(montant, "montant");
        if (montant.signum() < 0) {
            throw new IllegalArgumentException("Montant négatif");
        }
        montant = montant.setScale(2, RoundingMode.HALF_UP);
    }
}
