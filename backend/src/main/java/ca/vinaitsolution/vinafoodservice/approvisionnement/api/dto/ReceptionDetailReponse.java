package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Réception d'une commande envoyée (EF-39 à EF-42) : commande, état ({@code A_RECEVOIR} tant qu'elle n'est pas commencée), version
 * (aussi en {@code ETag}), bon de livraison, commencement et attestation, articles et leurs constats, montant des retours constatés,
 * demande de remboursement figée à l'attestation ; tant qu'elle n'est pas attestée, l'avis de livraison le plus récent du fournisseur,
 * proposé à la saisie ({@code null} s'il n'y en a pas, VF-53).
 */
public record ReceptionDetailReponse(CommandeReponse commande, String etat, long version, String numeroBonLivraison, LocalDate livreeLe,
                                     ActeReceptionReponse commencee, ActeReceptionReponse attestee, List<ArticleReceptionReponse> articles,
                                     BigDecimal montantRetours, RemboursementReceptionReponse remboursement,
                                     AvisLivraisonReceptionReponse avisLivraison) {

    public ReceptionDetailReponse {
        articles = List.copyOf(articles);
    }
}
