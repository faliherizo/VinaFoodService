package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Inscription en lot d'un stock présent : denrée, quantité et unité, péremption (exigée), numéro du fournisseur, lieu de stockage. */
public record LotDemande(UUID denreeId, BigDecimal quantite, UUID uniteId, LocalDate peremption, String numero, UUID lieuId) {
}
