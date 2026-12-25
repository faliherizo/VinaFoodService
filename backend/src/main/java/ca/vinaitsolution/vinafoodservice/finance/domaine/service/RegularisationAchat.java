package ca.vinaitsolution.vinafoodservice.finance.domaine.service;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Engagement et compte à payer d'une commande d'achat (EF-51 ; ADR 0160) : une commande envoyée engage sa valeur ; dès qu'elle est
 * reçue (réception attestée) ou facturée, l'engagement tombe à zéro et le compte à payer vaut le montant facturé, à défaut la valeur
 * reçue ; une commande annulée n'engage plus rien (VF-92). Chaque fait inscrit l'écart entre ces cibles et ce que le journal porte
 * déjà : rejouer un fait n'inscrit rien.
 */
public final class RegularisationAchat {

    private RegularisationAchat() {
    }

    /**
     * Faits connus de la commande : valeur commandée, valeur reçue (si attestée), montant facturé (s'il y a une facture) et son
     * annulation.
     */
    public record FaitsAchat(BigDecimal commande, Optional<BigDecimal> recue, Optional<BigDecimal> facturee, boolean estAnnulee) {

        public FaitsAchat {
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(recue, "recue");
            Objects.requireNonNull(facturee, "facturee");
        }

        /** Commande non annulée. */
        public FaitsAchat(BigDecimal commande, Optional<BigDecimal> recue, Optional<BigDecimal> facturee) {
            this(commande, recue, facturee, false);
        }
    }

    /** Ce que le journal porte déjà pour la commande : engagé et compte à payer. */
    public record Inscrit(BigDecimal engage, BigDecimal aPayer) {

        public Inscrit {
            Objects.requireNonNull(engage, "engage");
            Objects.requireNonNull(aPayer, "aPayer");
        }
    }

    /** Écarts à inscrire par nature (engagement, compte à payer), au cent ; une nature sans écart est absente. */
    public static Map<NatureEcriture, BigDecimal> ecarts(FaitsAchat faits, Inscrit inscrit) {
        boolean estConstate = faits.recue().isPresent() || faits.facturee().isPresent();
        BigDecimal cibleEngage = estConstate || faits.estAnnulee() ? BigDecimal.ZERO : faits.commande();
        BigDecimal cibleAPayer = faits.facturee().or(faits::recue).orElse(BigDecimal.ZERO);
        Map<NatureEcriture, BigDecimal> ecarts = new EnumMap<>(NatureEcriture.class);
        ajouter(ecarts, NatureEcriture.ENGAGEMENT, cibleEngage.subtract(inscrit.engage()));
        ajouter(ecarts, NatureEcriture.COMPTE_A_PAYER, cibleAPayer.subtract(inscrit.aPayer()));
        return ecarts;
    }

    private static void ajouter(Map<NatureEcriture, BigDecimal> ecarts, NatureEcriture nature, BigDecimal ecart) {
        BigDecimal arrondi = ecart.setScale(2, RoundingMode.HALF_UP);
        if (arrondi.signum() != 0) {
            ecarts.put(nature, arrondi);
        }
    }
}
