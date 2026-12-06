package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Ajustement motivé : quantité signée, dans l'unité choisie. */
public record AjustementDemande(UUID denreeId, BigDecimal quantite, UUID uniteId, UUID motifId, String commentaire) {
}
