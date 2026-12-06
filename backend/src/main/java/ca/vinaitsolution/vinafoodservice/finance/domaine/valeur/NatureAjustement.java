package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Nature d'une demande au fournisseur (EF-43) : un crédit quand la facture réclame plus que dû (prix au-dessus du prix convenu,
 * quantité facturée au-delà de la reçue), une charge quand elle réclame moins (sous-facturation). Le préfixe numérote la demande.
 */
public enum NatureAjustement {
    CREDIT("CR"),
    CHARGE("CH");

    private final String prefixe;

    NatureAjustement(String prefixe) {
        this.prefixe = prefixe;
    }

    public String prefixe() {
        return prefixe;
    }

    /** Crédit pour un écart positif, charge pour un écart négatif, aucune pour un écart nul. */
    public static Optional<NatureAjustement> de(BigDecimal ecart) {
        if (ecart.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(ecart.signum() > 0 ? CREDIT : CHARGE);
    }
}
