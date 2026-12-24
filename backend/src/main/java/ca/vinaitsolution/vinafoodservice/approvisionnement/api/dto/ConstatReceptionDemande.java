package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Constat d'un article livré, en unités de commande : quantité livrée ; qualité (non conforme : motif et quantité retournée exigés) ;
 * substitution ; date de péremption et numéro de lot du fournisseur inscrits (facultatifs ; lot : 1 à 40 caractères, lettres, chiffres,
 * espace, {@code . _ / -}) ; lieu de stockage du site où le lot est rangé (facultatif, VF-91 ; il exige une péremption ou un numéro de lot).
 */
public record ConstatReceptionDemande(BigDecimal quantiteLivree, Boolean estConforme, UUID motifRetourId, BigDecimal quantiteRetournee,
                                      SubstitutionReceptionDemande substitution, LocalDate peremptionLe, String numeroLot,
                                      UUID lieuStockageId) {
}
