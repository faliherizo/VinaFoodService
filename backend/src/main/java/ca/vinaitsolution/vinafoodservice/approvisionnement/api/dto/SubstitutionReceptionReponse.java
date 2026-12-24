package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;

/**
 * Substitution constatée : description, prix par unité de commande (absent : prix convenu), acceptation ; produit d'une autre denrée
 * choisi chez le fournisseur et écart de prix avec ses facteurs ({@code null} pour une substitution décrite seulement, VF-91).
 */
public record SubstitutionReceptionReponse(String description, BigDecimal prix, boolean estAcceptee, ProduitSubstitueReponse produit,
                                           EcartSubstitutionReponse ecart) {
}
