package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Variation signée de la quantité d'un lot, dans l'unité principale de sa denrée (ADR 0132), avec sa raison et le mouvement du
 * journal qui l'a produite, s'il y en a un.
 */
public record ImputationLot(LotId lot, BigDecimal quantite, RaisonImputation raison, Optional<MouvementId> mouvement) {

    public ImputationLot {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(raison, "raison");
        Objects.requireNonNull(mouvement, "mouvement");
        if (quantite.signum() == 0) {
            throw new IllegalArgumentException("une imputation de lot n'est jamais nulle");
        }
    }
}
