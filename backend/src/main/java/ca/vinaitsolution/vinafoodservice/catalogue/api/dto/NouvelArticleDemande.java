package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Nouvel article : fournisseur, code produit, format, unité de commande et unités principales par unité de commande. */
public record NouvelArticleDemande(UUID fournisseurId, String codeProduit, String format, UUID uniteCommandeId, BigDecimal facteur) {
}
