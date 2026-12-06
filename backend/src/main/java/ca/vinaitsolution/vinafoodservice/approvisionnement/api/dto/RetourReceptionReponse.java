package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Retour d'une demande de remboursement : denrée, motif, quantité en unités de commande, prix et montant. */
public record RetourReceptionReponse(UUID denreeId, String denree, UUID motifRetourId, BigDecimal quantite, BigDecimal prix,
                                     BigDecimal montant) {
}
