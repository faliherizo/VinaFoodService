package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Constat d'un article livré, en unités de commande : quantité livrée ; qualité (non conforme : motif et quantité retournée exigés) ;
 * substitution ; date de péremption inscrite.
 */
public record ConstatReceptionDemande(BigDecimal quantiteLivree, Boolean estConforme, UUID motifRetourId, BigDecimal quantiteRetournee,
                                      SubstitutionReceptionDemande substitution, LocalDate peremptionLe) {
}
