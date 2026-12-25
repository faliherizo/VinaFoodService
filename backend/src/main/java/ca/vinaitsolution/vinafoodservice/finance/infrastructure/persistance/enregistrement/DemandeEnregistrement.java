package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.enregistrement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Demande de crédit ou de charge et sa facture d'origine, lue par projection HQL ({@code select new}) : en-tête, suivi (actes
 * facultatifs, nuls tant qu'ils n'ont pas eu lieu), puis numéro et fournisseur de la facture ; enfin montant demandé, canal de la
 * réponse et montant accepté d'une acceptation partielle (ADR 0209).
 */
public record DemandeEnregistrement(UUID id, String numero, String nature, UUID factureId, UUID fournisseurId, UUID siteId,
                                    String devise, String motif, String etat, long version, String prepareePar, Instant prepareeLe,
                                    String modifiePar, Instant modifieLe, String emisePar, Instant emiseLe, String reponsePar,
                                    Instant reponseLe, String motifRefus, String regleePar, Instant regleeLe, String factureNumero,
                                    String fournisseurNom, BigDecimal montant, String reponseCanal,
                                    BigDecimal reponseMontantAccepte) {
}
