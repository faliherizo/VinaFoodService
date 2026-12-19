package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Lot reçu : denrée, quantité dans l'unité donnée, péremption, numéro du fournisseur, lieu de stockage. */
public record InscriptionLotSynchronisationDemande(UUID siteId, UUID denreeId, BigDecimal quantite, UUID uniteId, LocalDate peremption,
                                                   String numero, UUID lieuId) {
}
