package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Pertes en vigueur d'un objet (mets ou denrée) dans une période : somme des valeurs figées à l'écriture (vide si aucune n'est
 * valorisée), portions de mets perdues (zéro pour une denrée), valeur partielle et nombre de pertes non valorisées (ADR 0125).
 */
public record PertesValorisees(Optional<BigDecimal> valeur, BigDecimal portions, boolean estPartielle, int nonValorisees) {

    public PertesValorisees {
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(portions, "portions");
        if (nonValorisees < 0) {
            throw new IllegalArgumentException("Un nombre de pertes n'est jamais négatif");
        }
    }

    /** Apport à la période A, ou B ; une valeur manquante ou partielle rend la période partielle. */
    public Contribution contribution(boolean enB) {
        BigDecimal montant = valeur.orElse(BigDecimal.ZERO);
        boolean partielle = valeur.isEmpty() || estPartielle || nonValorisees > 0;
        Contribution.Montants montants = enB ? new Contribution.Montants(BigDecimal.ZERO, montant)
                : new Contribution.Montants(montant, BigDecimal.ZERO);
        Contribution.Montants quantites = enB ? new Contribution.Montants(BigDecimal.ZERO, portions)
                : new Contribution.Montants(portions, BigDecimal.ZERO);
        return new Contribution(montants, quantites, Attribution.NULLE,
                new Contribution.Lacunes(!enB && partielle, enB && partielle, 0, nonValorisees));
    }
}
