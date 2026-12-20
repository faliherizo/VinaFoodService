package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ce que l'avis de livraison le plus récent annonce pour un article (VF-55), proposé à la saisie hors ligne : numéro de l'avis, type du
 * constat, quantité annoncée en unités de commande (zéro pour un article manquant), lot et péremption annoncés, code de l'article livré
 * à la place pour une substitution.
 */
public record AnnonceAvisPaquetReponse(String numeroAvis, String type, BigDecimal quantite, String lot, LocalDate peremptionLe,
                                       String codeSubstitut) {
}
