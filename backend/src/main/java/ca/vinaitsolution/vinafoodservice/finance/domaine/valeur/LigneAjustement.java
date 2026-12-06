package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Ligne d'une demande de crédit ou de charge : la denrée facturée, son nom, l'écart signé retenu au contrôle et ses facteurs, figés à
 * la préparation (ADR 0104, 0147) ; un prix ou une réception corrigés ensuite ne changent pas une demande préparée.
 */
public record LigneAjustement(DenreeId denree, String designation, BigDecimal ecart, FacteursEcart facteurs) {

    public LigneAjustement {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(designation, "designation");
        Objects.requireNonNull(ecart, "ecart");
        Objects.requireNonNull(facteurs, "facteurs");
    }

    /** Montant demandé pour cette ligne : la valeur absolue de l'écart. */
    public BigDecimal montant() {
        return ecart.abs();
    }
}
