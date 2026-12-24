package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Réception d'une commande envoyée (EF-39 à EF-42) : commande, état ({@code A_RECEVOIR} tant qu'elle n'est pas commencée), version
 * (aussi en {@code ETag}), bon de livraison, commencement et attestation, articles et leurs constats, montant des retours constatés,
 * demande de remboursement figée à l'attestation ; tant qu'elle n'est pas attestée, l'avis de livraison le plus récent du fournisseur,
 * proposé à la saisie ({@code null} s'il n'y en a pas, VF-53). Livraison partielle (VF-91) : rang de la réception courante (1 pour la
 * première), reliquat ({@code AUCUN}, {@code ATTENDU}, {@code SOLDE}), solde du reliquat ({@code null} s'il n'est pas soldé) et
 * livraisons précédentes de la commande.
 */
public record ReceptionDetailReponse(CommandeReponse commande, String etat, int rang, String reliquat, SoldeReliquatReponse soldeReliquat,
                                     List<LivraisonPrecedenteReponse> livraisonsPrecedentes, long version, String numeroBonLivraison,
                                     LocalDate livreeLe,
                                     ActeReceptionReponse commencee, ActeReceptionReponse attestee, List<ArticleReceptionReponse> articles,
                                     BigDecimal montantRetours, RemboursementReceptionReponse remboursement,
                                     AvisLivraisonReceptionReponse avisLivraison) {

    public ReceptionDetailReponse {
        livraisonsPrecedentes = List.copyOf(livraisonsPrecedentes);
        articles = List.copyOf(articles);
    }
}
