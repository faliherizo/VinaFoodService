package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Ligne de commande : denrée (unité principale), article retenu (code, format, facteur), besoin des menus, stock, en attente et net en
 * unité principale, quantités proposée et commandée en unités de commande, prix convenu et montant.
 */
public record LigneCommandeReponse(UUID denreeId, String denree, UUID uniteId, UUID articleId, String codeProduit, String format,
                                   BigDecimal facteur, BigDecimal besoinMenus, BigDecimal stock, BigDecimal enAttente, BigDecimal net,
                                   BigDecimal proposee, BigDecimal quantite, BigDecimal prix, BigDecimal montant) {
}
