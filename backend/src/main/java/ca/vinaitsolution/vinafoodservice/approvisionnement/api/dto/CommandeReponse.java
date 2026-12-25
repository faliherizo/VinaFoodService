package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Commande listée : numéro, site, fournisseur (noms vides si l'organisation ne les connaît plus), livraison, état enregistré, montant,
 * lignes et statut affiché (VF-92 : dérivé de l'état, de la réception et des échecs d'envoi).
 */
public record CommandeReponse(UUID id, String numero, UUID siteId, String site, UUID fournisseurId, String fournisseur, LocalDate livraisonLe,
                              String etat, BigDecimal montant, int lignes, String statut) {
}
