package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Valeur comptable d'un fait dans une période (VF-51) : un montant (achats reçus, valeur d'inventaire, denrées consommées) et la
 * quantité qui le divise (présences ; zéro sans mesure). Estimée, elle repose en partie sur des présences prévues faute de
 * présences réelles (ADR 0179) : la ligne qui la reçoit est marquée comme telle, jamais présentée comme définitive.
 */
public record ValeurPeriode(BigDecimal montant, BigDecimal quantite, boolean estEstimee) {

    public ValeurPeriode {
        Objects.requireNonNull(montant, "montant");
        Objects.requireNonNull(quantite, "quantite");
        if (quantite.signum() < 0) {
            throw new IllegalArgumentException("Une quantité comptée n'est jamais négative");
        }
    }

    /** Un montant seul, sans quantité ni estimation. */
    public static ValeurPeriode montant(BigDecimal montant) {
        return new ValeurPeriode(montant, BigDecimal.ZERO, false);
    }

    /** Apport à la période A, ou B ; aucune attribution (seul le coût servi s'attribue). */
    public Contribution contribution(boolean enB) {
        Contribution.Montants montants = enB ? new Contribution.Montants(BigDecimal.ZERO, montant)
                : new Contribution.Montants(montant, BigDecimal.ZERO);
        Contribution.Montants quantites = enB ? new Contribution.Montants(BigDecimal.ZERO, quantite)
                : new Contribution.Montants(quantite, BigDecimal.ZERO);
        return new Contribution(montants, quantites, Attribution.NULLE,
                new Contribution.Lacunes(!enB && estEstimee, enB && estEstimee, 0, 0));
    }
}
