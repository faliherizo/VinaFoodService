package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Bilan d'une denrée sur une période (EF-35) : quantités entrées, utilisées et corrigées, appariées avec leur valeur. */
public record BilanDenreeVue(UUID denreeId, String code, String nom, UUID unitePrincipaleId, Totaux entrees, Totaux utilisations,
                             Totaux corrections) {

    /** Quantité et valeur d'une famille de mouvements. */
    public record Totaux(BigDecimal quantite, BigDecimal valeur) {

        public static final Totaux NULS = new Totaux(BigDecimal.ZERO, BigDecimal.ZERO);

        public Totaux plus(BigDecimal autreQuantite, BigDecimal autreValeur) {
            return new Totaux(quantite.add(autreQuantite), valeur.add(autreValeur));
        }
    }
}
