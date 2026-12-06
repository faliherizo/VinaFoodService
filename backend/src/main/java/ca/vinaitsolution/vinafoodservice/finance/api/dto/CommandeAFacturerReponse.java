package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Commande envoyée à facturer : destination, réception et articles commandés (préremplit la saisie d'une facture). */
public record CommandeAFacturerReponse(UUID commandeId, String numero, UUID fournisseurId, String fournisseurNom, UUID siteId,
                                       String siteNom, boolean receptionAttestee, LocalDate livreeLe, List<ArticleAFacturerReponse> articles) {

    /** Article commandé, reçu (nul tant que la réception n'est pas attestée) et prix de la commande. */
    public record ArticleAFacturerReponse(UUID denreeId, String designation, String codeProduit, String format,
                                          BigDecimal quantiteCommandee, BigDecimal quantiteRecue, BigDecimal prixCommande) {
    }
}
