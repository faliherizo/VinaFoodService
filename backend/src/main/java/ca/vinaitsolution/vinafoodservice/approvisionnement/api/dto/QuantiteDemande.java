package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;

/** Quantité commandée d'une ligne, en unités de commande du fournisseur (0 retire la denrée du bon). */
public record QuantiteDemande(BigDecimal quantite) {
}
