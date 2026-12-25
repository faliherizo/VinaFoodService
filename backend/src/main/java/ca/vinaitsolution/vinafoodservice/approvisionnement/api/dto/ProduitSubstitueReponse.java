package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Produit d'une autre denrée livré à la place (VF-91) : denrée, article du fournisseur, conditionnement et prix convenu figés au constat. */
public record ProduitSubstitueReponse(UUID denreeId, String denree, UUID articleId, String codeProduit, String format, BigDecimal facteur,
                                      UUID uniteId, BigDecimal prixConvenu) {
}
