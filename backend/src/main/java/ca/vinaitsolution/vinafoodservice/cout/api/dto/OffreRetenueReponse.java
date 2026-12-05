package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Offre retenue pour une ligne : fournisseur, article, prix par unité de commande et coût par unité principale (4 décimales). */
public record OffreRetenueReponse(UUID fournisseurId, String fournisseur, UUID articleId, String codeProduit, String format, BigDecimal prix,
                           BigDecimal coutUnitaire) {
}
