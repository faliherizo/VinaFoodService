package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Part d'un lot dans une ligne de transfert (VF-58 ; ADR 0185) : le lot désigné et la quantité, positive, dans l'unité principale de
 * sa denrée. À la sortie, le lot désigné au site émetteur ; à l'entrée, le lot d'origine dont le lot reçu hérite ; au retour, le lot
 * de l'émetteur qui retrouve sa quantité.
 */
public record PartLot(LotId lot, BigDecimal quantite) {

    public PartLot {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(quantite, "quantite");
        if (quantite.signum() <= 0) {
            throw new IllegalArgumentException("la part d'un lot est positive");
        }
    }
}
