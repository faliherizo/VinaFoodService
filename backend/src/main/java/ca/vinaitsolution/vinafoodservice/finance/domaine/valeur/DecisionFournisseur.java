package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Décision du fournisseur sur une demande émise (ADR 0174, 0209) : acceptée, en entier ou en partie (montant accepté), ou refusée avec
 * son motif. La cohérence avec le montant demandé est vérifiée par la demande.
 */
public record DecisionFournisseur(boolean estAcceptee, Optional<BigDecimal> montantAccepte, Optional<Justification> motifRefus) {

    public DecisionFournisseur {
        Objects.requireNonNull(montantAccepte, "montantAccepte");
        Objects.requireNonNull(motifRefus, "motifRefus");
    }
}
