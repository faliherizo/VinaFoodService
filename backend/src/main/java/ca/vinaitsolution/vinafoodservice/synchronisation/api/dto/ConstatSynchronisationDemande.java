package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Constat d'un article reçu, sur la version lue de la réception (unités de commande) ; date de péremption et numéro de lot du
 * fournisseur facultatifs (VF-55).
 */
public record ConstatSynchronisationDemande(UUID commandeId, UUID denreeId, Long versionLue, BigDecimal quantiteLivree,
                                            Boolean estConforme, UUID motifRetourId, BigDecimal quantiteRetournee,
                                            LocalDate peremptionLe, String numeroLot) {
}
