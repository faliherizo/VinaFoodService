package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Taux de change appliqué à une pièce (EF-43, EF-51 ; ADR 0172) : de sa devise vers la devise de tenue du tenant, en vigueur depuis
 * sa date d'effet. Figé à la saisie, pour qu'un rapport rejoué donne le même résultat. Une pièce dans la devise de tenue porte le
 * taux 1, daté de la pièce.
 */
public record TauxApplique(Devise source, Devise cible, LocalDate dateEffet, BigDecimal taux) {

    public TauxApplique {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(cible, "cible");
        Objects.requireNonNull(dateEffet, "dateEffet");
        Objects.requireNonNull(taux, "taux");
        if (taux.signum() <= 0) {
            throw new IllegalArgumentException("taux de change");
        }
    }

    /** Taux 1 d'une pièce déjà dans la devise de tenue, daté de la pièce. */
    public static TauxApplique identite(Devise devise, LocalDate jour) {
        return new TauxApplique(devise, devise, jour, BigDecimal.ONE);
    }

    /** Vrai si la pièce est dans une autre devise que la devise de tenue. */
    public boolean estConversion() {
        return !source.equals(cible);
    }
}
