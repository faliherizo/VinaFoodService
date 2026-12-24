package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dernier constat d'un article, en unités de commande : livrée, retournée, gardée ; motif du retour ; substitution ; péremption et
 * numéro de lot du fournisseur ; lieu de stockage du lot (VF-91) ; écart au bon ({@code EXACT}, {@code MANQUANT}, {@code EN_TROP},
 * EF-41) ; saisie.
 */
public record ConstatReceptionReponse(BigDecimal quantiteLivree, BigDecimal quantiteRetournee, BigDecimal quantiteAcceptee,
                                      UUID motifRetourId, SubstitutionReceptionReponse substitution, LocalDate peremptionLe,
                                      String numeroLot, UUID lieuStockageId, String ecart, ActeReceptionReponse saisie) {
}
