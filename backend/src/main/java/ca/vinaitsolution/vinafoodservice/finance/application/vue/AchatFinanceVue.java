package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande envoyée vue par la finance (EF-51) : numéro, site livré, valeur commandée (quantités commandées × prix figés) et, une fois
 * la réception attestée, jour de livraison et valeur reçue (quantités gardées × prix figés) ; son annulation après l'envoi (VF-92).
 */
public record AchatFinanceVue(String numero, UUID site, BigDecimal valeurCommandee, Optional<ReceptionFinance> reception,
                              boolean estAnnulee) {

    /** Réception attestée : jour de livraison et valeur gardée. */
    public record ReceptionFinance(LocalDate livreeLe, BigDecimal valeurRecue) {

        public ReceptionFinance {
            Objects.requireNonNull(livreeLe, "livreeLe");
            Objects.requireNonNull(valeurRecue, "valeurRecue");
        }
    }

    public AchatFinanceVue {
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(valeurCommandee, "valeurCommandee");
        Objects.requireNonNull(reception, "reception");
    }

    /** Commande envoyée non annulée. */
    public AchatFinanceVue(String numero, UUID site, BigDecimal valeurCommandee, Optional<ReceptionFinance> reception) {
        this(numero, site, valeurCommandee, reception, false);
    }
}
