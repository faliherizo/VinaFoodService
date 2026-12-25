package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;

/**
 * Écart de prix d'une substitution par une autre denrée et ses facteurs (VF-91) : prix par unité de commande de l'article commandé et du
 * substitut, écart, facteurs de conditionnement et prix par unité principale de l'un et de l'autre.
 */
public record EcartSubstitutionReponse(BigDecimal prixCommande, BigDecimal prixSubstitut, BigDecimal ecartPrix, BigDecimal facteurCommande,
                                       BigDecimal facteurSubstitut, BigDecimal prixUnitaireCommande, BigDecimal prixUnitaireSubstitut) {
}
